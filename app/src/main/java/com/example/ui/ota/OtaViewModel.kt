package com.example.ui.ota

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.OtaRepository
import com.example.data.model.CURRENT_OTA_RELEASE_VERSION
import com.example.data.model.EXPECTED_STUDIO_SIGNATURE
import com.example.data.model.OtaConfig
import com.example.data.model.OtaItem
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class OtaViewModel(
    private val repository: OtaRepository,
    private val currentUserId: String,
) : ViewModel() {

    val configState: StateFlow<UiState<OtaConfig?>> = repository.observeOtaConfig(currentUserId)
        .map<OtaConfig?, UiState<OtaConfig?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing OTA config", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to observe OTA config"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val itemsState: StateFlow<UiState<List<OtaItem>>> = repository.observeOtaItems(currentUserId)
        .map<List<OtaItem>, UiState<List<OtaItem>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing OTA items", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to observe OTA items"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _language = MutableStateFlow(OtaLanguage.HINDI)
    val language: StateFlow<OtaLanguage> = _language.asStateFlow()

    private val _isSaving = MutableStateFlow(false)
    val isSaving: StateFlow<Boolean> = _isSaving.asStateFlow()

    private val _feedbackMessage = MutableStateFlow<String?>(null)
    val feedbackMessage: StateFlow<String?> = _feedbackMessage.asStateFlow()

    init {
        seedIfNeeded()
    }

    fun seedIfNeeded() {
        viewModelScope.launch {
            repository.ensureDefaultOtaSeeded(currentUserId)
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to initialize OTA config"
                }
        }
    }

    fun setLanguage(lang: OtaLanguage) {
        _language.value = lang
    }

    fun clearFeedback() {
        _feedbackMessage.value = null
    }

    fun saveConfig(updated: OtaConfig) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.saveOtaConfig(currentUserId, updated)
                .onSuccess {
                    _feedbackMessage.value = if (_language.value == OtaLanguage.HINDI) {
                        "OTA कॉन्फ़िग v${updated.version} लाइव सिंक हो गया!"
                    } else {
                        "OTA config v${updated.version} synced live!"
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to save OTA config"
                }
            _isSaving.value = false
        }
    }

    fun testUntrustedSignature(current: OtaConfig) {
        saveConfig(
            current.copy(
                fromGoogle = false,
                signature = "UNTRUSTED-EXTERNAL-SIG-999",
                source = "Unknown Mirror",
            )
        )
    }

    fun restoreVerifiedSignature(current: OtaConfig) {
        val targetVersion = maxOf(current.version, CURRENT_OTA_RELEASE_VERSION)
        val preset = OtaConfig.googleOtaV3Preset(currentUserId)
        saveConfig(
            current.copy(
                otaEnabled = true,
                fromGoogle = true,
                provider = "Google",
                version = targetVersion,
                signature = EXPECTED_STUDIO_SIGNATURE,
                source = "Google AI Studio",
                appTitle = if (current.version < CURRENT_OTA_RELEASE_VERSION) preset.appTitle else current.appTitle,
                notice = if (current.version < CURRENT_OTA_RELEASE_VERSION) preset.notice else current.notice,
                themeColor = if (current.version < CURRENT_OTA_RELEASE_VERSION) preset.themeColor else current.themeColor,
                newFeatureEnabled = true,
                newFeatureTitle = if (current.version < CURRENT_OTA_RELEASE_VERSION) preset.newFeatureTitle else current.newFeatureTitle,
                newFeatureDesc = if (current.version < CURRENT_OTA_RELEASE_VERSION) preset.newFeatureDesc else current.newFeatureDesc,
            )
        )
    }

    fun syncOtaBackendNow() {
        saveConfig(OtaConfig.googleOtaV3Preset(currentUserId))
    }

    fun addItem(title: String, desc: String, tag: String, nextOrder: Long) {
        viewModelScope.launch {
            _isSaving.value = true
            repository.addOtaItem(
                userId = currentUserId,
                title = title,
                desc = desc,
                tag = tag,
                enabled = true,
                sortOrder = nextOrder,
            ).onSuccess {
                _feedbackMessage.value = if (_language.value == OtaLanguage.HINDI) {
                    "नया OTA कार्ड जोड़ा गया"
                } else {
                    "New OTA card added"
                }
            }.onFailure { err ->
                _feedbackMessage.value = err.localizedMessage ?: "Failed to add card"
            }
            _isSaving.value = false
        }
    }

    fun toggleItem(item: OtaItem) {
        viewModelScope.launch {
            repository.toggleOtaItem(currentUserId, item.id, !item.enabled)
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to update card"
                }
        }
    }

    fun deleteItem(itemId: String) {
        viewModelScope.launch {
            repository.deleteOtaItem(currentUserId, itemId)
                .onSuccess {
                    _feedbackMessage.value = if (_language.value == OtaLanguage.HINDI) {
                        "OTA कार्ड हटाया गया"
                    } else {
                        "OTA card deleted"
                    }
                }
                .onFailure { err ->
                    _feedbackMessage.value = err.localizedMessage ?: "Failed to delete card"
                }
        }
    }

    private companion object {
        const val TAG = "OtaViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
