package com.example.data.firebase

import android.content.Context
import com.example.R
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.ChatUserProfile
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class ChatRepository(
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
            ?: throw IllegalStateException("User must be signed in with Google before using Neon Chat.")
    }

    fun observeMyProfile(userId: String): Flow<ChatUserProfile?> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val docRef = db.collection("users").document(uid)
        val path = docRef.path
        emitAll(
            docRef.snapshots()
                .map { snapshot ->
                    if (snapshot.exists()) {
                        snapshot.toObject(
                            ChatUserProfile::class.java,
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

    fun observeMyChats(userId: String): Flow<List<ChatThread>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val colRef = db.collection("chats")
        val path = colRef.path
        emitAll(
            colRef.whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatThread::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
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

    fun observeMessages(userId: String, chatId: String): Flow<List<ChatMessage>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val colRef = db.collection("chats").document(chatId).collection("messages")
        val path = colRef.path
        emitAll(
            colRef.whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        ChatMessage::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedBy { it.createdAt ?: Timestamp(0, 0) }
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

    fun observeMyCalls(userId: String): Flow<List<CallSession>> = flow {
        val uid = requireUserId()
        check(uid == userId) { "Signed-in user mismatch" }
        val colRef = db.collection("calls")
        val path = colRef.path
        emitAll(
            colRef.whereArrayContains("participantIds", uid)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CallSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: Timestamp(0, 0) }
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

    suspend fun setUsername(userId: String, rawUsername: String, displayNameRaw: String): Result<String> {
        val cleanUsername = rawUsername.trim().removePrefix("@").lowercase()
        val cleanDisplayName = displayNameRaw.trim().ifBlank { cleanUsername }.take(60)
        val userPath = "users/$userId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(cleanUsername.matches(Regex("^[a-z0-9_]{3,24}$"))) {
                "Username must be 3-24 characters (a-z, 0-9, _)"
            }

            val usernameRef = db.collection("usernames").document(cleanUsername)
            val existingHandle = usernameRef.get().await()
            if (existingHandle.exists()) {
                val owner = existingHandle.getString("userId")
                if (owner != null && owner != uid) {
                    throw IllegalStateException("Username @$cleanUsername is already taken.")
                }
            }

            val userRef = db.collection("users").document(uid)
            val existingUser = userRef.get().await()
            val oldUsername = existingUser.getString("username")

            val batch = db.batch()
            if (existingUser.exists()) {
                batch.update(
                    userRef,
                    mapOf(
                        "username" to cleanUsername,
                        "displayName" to cleanDisplayName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    userRef,
                    mapOf(
                        "userId" to uid,
                        "username" to cleanUsername,
                        "displayName" to cleanDisplayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (existingHandle.exists()) {
                batch.update(
                    usernameRef,
                    mapOf(
                        "displayName" to cleanDisplayName,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            } else {
                batch.set(
                    usernameRef,
                    mapOf(
                        "userId" to uid,
                        "username" to cleanUsername,
                        "displayName" to cleanDisplayName,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                )
            }

            if (!oldUsername.isNullOrBlank() && oldUsername != cleanUsername) {
                batch.delete(db.collection("usernames").document(oldUsername))
            }

            batch.commit().await()
            Result.success(cleanUsername)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, userPath)
            Result.failure(e)
        }
    }

    suspend fun startOrOpenChatByQuery(
        myUid: String,
        myLabel: String,
        queryRaw: String,
        existingChats: List<ChatThread>,
    ): Result<ChatThread> {
        val query = queryRaw.trim()
        return try {
            val uid = requireUserId()
            check(uid == myUid) { "Signed-in user changed" }
            require(query.isNotEmpty()) { "Enter a @username or user ID" }

            var targetUid: String? = null
            var targetLabel: String? = null

            val cleanHandle = query.removePrefix("@").lowercase()
            if (cleanHandle.matches(Regex("^[a-z0-9_]{3,24}$"))) {
                val handleSnap = db.collection("usernames").document(cleanHandle).get().await()
                if (handleSnap.exists()) {
                    targetUid = handleSnap.getString("userId")
                    targetLabel = "@${handleSnap.getString("username") ?: cleanHandle}"
                }
            }

            if (targetUid == null && query.matches(Regex("^[a-zA-Z0-9_\\-]{3,128}$"))) {
                val userSnap = db.collection("users").document(query).get().await()
                if (userSnap.exists()) {
                    targetUid = userSnap.id
                    val uname = userSnap.getString("username")
                    targetLabel = if (!uname.isNullOrBlank()) "@$uname" else (userSnap.getString("displayName") ?: query.take(12))
                } else if (query == uid) {
                    targetUid = uid
                    targetLabel = myLabel
                }
            }

            val peerUid = targetUid ?: throw IllegalArgumentException("User not found for '$query'")
            val peerLabel = targetLabel ?: query.take(24)

            val sortedIds = listOf(uid, peerUid).sorted()
            val chatId = "${sortedIds[0]}_${sortedIds[1]}"

            val existing = existingChats.firstOrNull { it.id == chatId }
            if (existing != null) {
                return Result.success(existing)
            }

            val labelA = if (sortedIds[0] == uid) myLabel.take(60) else peerLabel.take(60)
            val labelB = if (sortedIds[1] == uid) myLabel.take(60) else peerLabel.take(60)

            val chatRef = db.collection("chats").document(chatId)
            chatRef.set(
                mapOf(
                    "participantIds" to sortedIds,
                    "participantLabelA" to labelA,
                    "participantLabelB" to labelB,
                    "lastMessage" to "Chat started",
                    "lastMessageType" to "TEXT",
                    "lastSenderId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()

            Result.success(
                ChatThread(
                    id = chatId,
                    participantIds = sortedIds,
                    participantLabelA = labelA,
                    participantLabelB = labelB,
                    lastMessage = "Chat started",
                    lastMessageType = "TEXT",
                    lastSenderId = uid,
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, "chats")
            Result.failure(e)
        }
    }

    suspend fun sendMessage(
        userId: String,
        senderUsername: String,
        chat: ChatThread,
        type: String,
        text: String = "",
        mediaBase64: String = "",
        durationSec: Long = 0L,
    ): Result<Unit> {
        val chatPath = "chats/${chat.id}/messages"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(chat.id.isNotBlank() && chat.participantIds.size == 2) { "Invalid chat thread" }
            val cleanText = text.trim().take(1000)
            require(mediaBase64.length <= 450000) { "Media payload exceeds 450KB limit" }
            require(durationSec in 0L..120L) { "Voice duration must be 0-120 seconds" }
            if (type == "TEXT") {
                require(cleanText.isNotEmpty()) { "Message text cannot be empty" }
            }

            val chatRef = db.collection("chats").document(chat.id)
            val msgRef = chatRef.collection("messages").document()
            val preview = when (type) {
                "PHOTO" -> if (cleanText.isNotBlank()) "📷 $cleanText" else "📷 Photo"
                "VOICE" -> "🎤 Voice (${durationSec}s)"
                else -> cleanText
            }

            val batch = db.batch()
            batch.set(
                msgRef,
                mapOf(
                    "chatId" to chat.id,
                    "senderId" to uid,
                    "senderUsername" to senderUsername.ifBlank { "user" }.take(60),
                    "participantIds" to chat.participantIds,
                    "type" to type,
                    "text" to cleanText,
                    "mediaBase64" to mediaBase64,
                    "durationSec" to durationSec,
                    "createdAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.update(
                chatRef,
                mapOf(
                    "lastMessage" to preview.take(1000),
                    "lastMessageType" to type,
                    "lastSenderId" to uid,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            )
            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, chatPath)
            Result.failure(e)
        }
    }

    suspend fun startCall(
        userId: String,
        callerUsername: String,
        chat: ChatThread,
        callType: CallType,
    ): Result<String> {
        val docRef = db.collection("calls").document()
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            val calleeId = chat.peerUid(uid)
            docRef.set(
                mapOf(
                    "chatId" to chat.id,
                    "callerId" to uid,
                    "callerUsername" to callerUsername.ifBlank { "user" }.take(60),
                    "calleeId" to calleeId,
                    "participantIds" to chat.participantIds,
                    "callType" to callType.name,
                    "status" to CallStatus.RINGING.name,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docRef.path)
            Result.failure(e)
        }
    }

    suspend fun updateCallStatus(userId: String, callId: String, status: CallStatus): Result<Unit> {
        val docPath = "calls/$callId"
        return try {
            val uid = requireUserId()
            check(uid == userId) { "Signed-in user changed" }
            require(callId.isNotBlank()) { "Call ID required" }
            db.collection("calls").document(callId)
                .update(
                    mapOf(
                        "status" to status.name,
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
}
