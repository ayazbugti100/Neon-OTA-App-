package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CURRENT_OTA_RELEASE_VERSION
import com.example.data.model.DEFAULT_OTA_CONFIG_ID
import com.example.data.model.OtaConfig
import com.example.data.model.OtaItem
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class OtaRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
    }

    fun observeOtaConfig(userId: String): Flow<OtaConfig?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user listener." }
        val docRef = db.collection("users").document(uid)
            .collection("ota_configs").document(DEFAULT_OTA_CONFIG_ID)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            OtaConfig::class.java,
                            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                        )
                    } else {
                        null
                    }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.GET, path)
                    }
                    throw error
                }
        )
    }

    fun observeOtaItems(userId: String): Flow<List<OtaItem>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch; refusing cross-user listener." }
        val colRef = db.collection("users").document(uid).collection("ota_items")
        val path = colRef.path
        emitAll(
            colRef.orderBy("sortOrder", Query.Direction.ASCENDING)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        OtaItem::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    )
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(exceptionToLog, OperationType.LIST, path)
                    }
                    throw error
                }
        )
    }

    suspend fun ensureDefaultOtaSeeded(userId: String): Result<Unit> {
        val configPath = "users/$userId/ota_configs/$DEFAULT_OTA_CONFIG_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val userDoc = db.collection("users").document(uid)
            val configRef = userDoc.collection("ota_configs").document(DEFAULT_OTA_CONFIG_ID)
            val existingConfig = configRef.get().await()
            val v4Preset = OtaConfig.googleOtaV3Preset(uid)
            val currentParsed = if (existingConfig.exists()) {
                existingConfig.toObject(OtaConfig::class.java)
            } else {
                null
            }
            val needsInitialSeed = !existingConfig.exists()
            val needsUpgrade = existingConfig.exists() &&
                (currentParsed == null || currentParsed.version < CURRENT_OTA_RELEASE_VERSION)
            val needsSignatureRepair = existingConfig.exists() &&
                (currentParsed == null || !currentParsed.isSignatureValid)

            if (needsInitialSeed) {
                configRef.set(v4Preset.toCreateMap(uid)).await()
            } else if (needsUpgrade || needsSignatureRepair) {
                configRef.update(v4Preset.toUpdateMap()).await()
            }

            if (needsInitialSeed || needsUpgrade) {
                val itemsCol = userDoc.collection("ota_items")
                val existingItemsCheck = if (needsInitialSeed) itemsCol.limit(1).get().await().isEmpty else true
                if (existingItemsCheck) {
                    val starterItems = listOf(
                        Triple(
                            "Neon Chat v4: Live Device Sync",
                            "यह अपडेट बिना नया APK डाउनलोड किए OTA v4 के ज़रिए लाइव सिंक हुआ है — 'Hi', फ़ोटो, वॉइस और कॉल सक्रिय हैं।",
                            "GOOGLE V4"
                        ),
                        Triple(
                            "White Theme & Blue Header UI",
                            "क्लीन व्हाइट थीम, ब्लू हेडर और '@username' चैट सपोर्ट अब लाइव OTA चैनल से सिंक हो रहे हैं।",
                            "REALTIME"
                        ),
                        Triple(
                            "Google Signature Integrity Guard",
                            "हर OTA अपडेट को fromGoogle == true और Google सिग्नेचर से वेरीफ़ाई किया जाता है।",
                            "VERIFIED"
                        ),
                    )
                    starterItems.forEachIndexed { index, (title, desc, tag) ->
                        val itemRef = itemsCol.document("starter_${index + 1}")
                        val existingItem = itemRef.get().await()
                        if (existingItem.exists()) {
                            itemRef.update(
                                mapOf(
                                    "title" to title,
                                    "desc" to desc,
                                    "tag" to tag,
                                    "enabled" to true,
                                    "sortOrder" to (index + 1).toLong(),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            ).await()
                        } else if (needsInitialSeed) {
                            itemRef.set(
                                mapOf(
                                    "userId" to uid,
                                    "title" to title,
                                    "desc" to desc,
                                    "tag" to tag,
                                    "enabled" to true,
                                    "sortOrder" to (index + 1).toLong(),
                                    "createdAt" to FieldValue.serverTimestamp(),
                                    "updatedAt" to FieldValue.serverTimestamp(),
                                )
                            ).await()
                        }
                    }
                }
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, configPath)
            Result.failure(e)
        }
    }

    suspend fun saveOtaConfig(userId: String, config: OtaConfig): Result<Unit> {
        val docPath = "users/$userId/ota_configs/$DEFAULT_OTA_CONFIG_ID"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            validateOtaConfigInput(config)
            val docRef = db.collection("users").document(uid)
                .collection("ota_configs").document(DEFAULT_OTA_CONFIG_ID)
            val existing = docRef.get().await()
            if (existing.exists()) {
                docRef.update(config.toUpdateMap()).await()
            } else {
                docRef.set(config.toCreateMap(uid)).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun addOtaItem(
        userId: String,
        title: String,
        desc: String,
        tag: String,
        enabled: Boolean,
        sortOrder: Long,
    ): Result<Unit> {
        var docPath = "users/$userId/ota_items"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            val cleanTitle = title.trim()
            val cleanDesc = desc.trim()
            val cleanTag = tag.trim().ifBlank { "OTA" }
            require(cleanTitle.isNotEmpty() && cleanTitle.length <= 120) {
                "Title must be 1 to 120 characters."
            }
            require(cleanDesc.length <= 500) {
                "Description must be 500 characters or fewer."
            }
            require(cleanTag.length <= 40) {
                "Tag must be 40 characters or fewer."
            }
            require(sortOrder in 0L..10000L) {
                "Sort order must be between 0 and 10000."
            }
            val docRef = db.collection("users").document(uid).collection("ota_items").document()
            docPath = docRef.path
            docRef.set(
                mapOf(
                    "userId" to uid,
                    "title" to cleanTitle,
                    "desc" to cleanDesc,
                    "tag" to cleanTag,
                    "enabled" to enabled,
                    "sortOrder" to sortOrder,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleOtaItem(userId: String, itemId: String, enabled: Boolean): Result<Unit> {
        val docPath = "users/$userId/ota_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(itemId.isNotBlank()) { "Item ID must not be blank." }
            db.collection("users").document(uid)
                .collection("ota_items").document(itemId)
                .update(
                    mapOf(
                        "enabled" to enabled,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteOtaItem(userId: String, itemId: String): Result<Unit> {
        val docPath = "users/$userId/ota_items/$itemId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed; refusing cross-user write." }
            require(itemId.isNotBlank()) { "Item ID must not be blank." }
            db.collection("users").document(uid)
                .collection("ota_items").document(itemId)
                .delete()
                .await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    private fun validateOtaConfigInput(config: OtaConfig) {
        require(config.syncChannel.trim().length in 1..80) { "Sync channel must be 1 to 80 characters." }
        require(config.provider.trim().length in 1..80) { "Provider must be 1 to 80 characters." }
        require(config.version in 1L..999999L) { "Version must be between 1 and 999999." }
        require(config.signature.trim().length in 1..120) { "Signature must be 1 to 120 characters." }
        require(config.source.trim().length in 1..80) { "Source must be 1 to 80 characters." }
        require(config.appTitle.trim().length in 1..80) { "App title must be 1 to 80 characters." }
        require(config.notice.trim().length <= 500) { "Notice must be 500 characters or fewer." }
        require(config.themeColor.trim().matches(Regex("^#[0-9A-Fa-f]{6}$"))) {
            "Theme color must be a valid #RRGGBB hex code."
        }
        require(config.newFeatureTitle.trim().length <= 120) {
            "Feature title must be 120 characters or fewer."
        }
        require(config.newFeatureDesc.trim().length <= 500) {
            "Feature description must be 500 characters or fewer."
        }
    }
}
