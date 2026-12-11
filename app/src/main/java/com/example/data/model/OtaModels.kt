package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

const val EXPECTED_STUDIO_SIGNATURE = "GOOGLE-OTA-FEATURE-UPDATE-SIG-01"
const val BASE_APP_VERSION = 1L
const val DEFAULT_OTA_CONFIG_ID = "ota_config"

enum class OtaLanguage {
    HINDI,
    ENGLISH,
}

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class OtaConfig(
    @DocumentId val id: String = "",
    val userId: String = "",
    val otaEnabled: Boolean = true,
    val syncChannel: String = "firebase-realtime-ota",
    val fromGoogle: Boolean = true,
    val provider: String = "Google",
    val version: Long = 3L,
    val signature: String = EXPECTED_STUDIO_SIGNATURE,
    val source: String = "Google AI Studio",
    val appTitle: String = "Neon OTA App",
    val notice: String = "Google की तरफ से नया फीचर अपडेट आया है! Firebase OTA से सिंक हो रहा है।",
    val themeColor: String = "#00F3FF",
    val newFeatureEnabled: Boolean = true,
    val newFeatureTitle: String = "Google Smart Video & Concept Engine",
    val newFeatureDesc: String = "यह अपडेट बिना नया APK डाउनलोड किए OTA के ज़रिए लाइव सिंक हुआ है।",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val isSignatureValid: Boolean
        get() = fromGoogle && signature.trim() == EXPECTED_STUDIO_SIGNATURE

    val isUpdatedOverBase: Boolean
        get() = otaEnabled && version >= BASE_APP_VERSION

    fun toCreateMap(ownerUid: String): Map<String, Any> = mapOf(
        "userId" to ownerUid,
        "otaEnabled" to otaEnabled,
        "syncChannel" to syncChannel.trim(),
        "fromGoogle" to fromGoogle,
        "provider" to provider.trim(),
        "version" to version,
        "signature" to signature.trim(),
        "source" to source.trim(),
        "appTitle" to appTitle.trim(),
        "notice" to notice.trim(),
        "themeColor" to themeColor.trim().uppercase(),
        "newFeatureEnabled" to newFeatureEnabled,
        "newFeatureTitle" to newFeatureTitle.trim(),
        "newFeatureDesc" to newFeatureDesc.trim(),
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    fun toUpdateMap(): Map<String, Any> = mapOf(
        "otaEnabled" to otaEnabled,
        "syncChannel" to syncChannel.trim(),
        "fromGoogle" to fromGoogle,
        "provider" to provider.trim(),
        "version" to version,
        "signature" to signature.trim(),
        "source" to source.trim(),
        "appTitle" to appTitle.trim(),
        "notice" to notice.trim(),
        "themeColor" to themeColor.trim().uppercase(),
        "newFeatureEnabled" to newFeatureEnabled,
        "newFeatureTitle" to newFeatureTitle.trim(),
        "newFeatureDesc" to newFeatureDesc.trim(),
        "updatedAt" to FieldValue.serverTimestamp(),
    )

    companion object {
        fun googleOtaV3Preset(uid: String = ""): OtaConfig = OtaConfig(
            userId = uid,
            otaEnabled = true,
            syncChannel = "firebase-realtime-ota",
            fromGoogle = true,
            provider = "Google",
            version = 3L,
            signature = EXPECTED_STUDIO_SIGNATURE,
            source = "Google AI Studio",
            appTitle = "Neon OTA App",
            notice = "Google की तरफ से नया फीचर अपडेट आया है! Firebase OTA से सिंक हो रहा है।",
            themeColor = "#00F3FF",
            newFeatureEnabled = true,
            newFeatureTitle = "Google Smart Video & Concept Engine",
            newFeatureDesc = "यह अपडेट बिना नया APK डाउनलोड किए OTA के ज़रिए लाइव सिंक हुआ है।",
        )
    }
}

@Keep
@IgnoreExtraProperties
data class OtaItem(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val desc: String = "",
    val tag: String = "OTA",
    val enabled: Boolean = true,
    val sortOrder: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)
