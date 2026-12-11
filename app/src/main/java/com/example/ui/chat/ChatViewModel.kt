package com.example.ui.chat

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.firebase.ChatRepository
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatThread
import com.example.data.model.ChatUserProfile
import com.example.data.model.UiState
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class)
class ChatViewModel(
    private val repository: ChatRepository,
    val currentUserId: String,
    private val googleDisplayName: String,
) : ViewModel() {

    val profileState: StateFlow<UiState<ChatUserProfile?>> = repository.observeMyProfile(currentUserId)
        .map<ChatUserProfile?, UiState<ChatUserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load profile"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val chatsState: StateFlow<UiState<List<ChatThread>>> = repository.observeMyChats(currentUserId)
        .map<List<ChatThread>, UiState<List<ChatThread>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing chats", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to load chats"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    val callsState: StateFlow<UiState<List<CallSession>>> = repository.observeMyCalls(currentUserId)
        .map<List<CallSession>, UiState<List<CallSession>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing calls", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to observe calls"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading,
        )

    private val _selectedChat = MutableStateFlow<ChatThread?>(null)
    val selectedChat: StateFlow<ChatThread?> = _selectedChat.asStateFlow()

    val messagesState: StateFlow<UiState<List<ChatMessage>>> = _selectedChat
        .flatMapLatest { chat ->
            if (chat == null) {
                flowOf<UiState<List<ChatMessage>>>(UiState.Success(emptyList()))
            } else {
                repository.observeMessages(currentUserId, chat.id)
                    .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
                    .catch { error ->
                        val firestoreError = generateSequence(error) { it.cause }
                            .filterIsInstance<FirebaseFirestoreException>()
                            .firstOrNull()
                        if (firestoreError == null && error is CancellationException) throw error
                        val rootError = firestoreError ?: error
                        Log.w(TAG, "Error observing messages", rootError)
                        emit(UiState.Error(rootError.message ?: "Failed to load messages"))
                    }
            }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Success(emptyList()),
        )

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    private val _chatFeedback = MutableStateFlow<String?>(null)
    val chatFeedback: StateFlow<String?> = _chatFeedback.asStateFlow()

    fun clearFeedback() {
        _chatFeedback.value = null
    }

    fun selectChat(chat: ChatThread?) {
        _selectedChat.value = chat
    }

    fun saveUsername(rawUsername: String, onSuccess: () -> Unit = {}) {
        viewModelScope.launch {
            _isBusy.value = true
            val name = googleDisplayName.ifBlank { rawUsername.trim().removePrefix("@") }
            repository.setUsername(currentUserId, rawUsername, name)
                .onSuccess { handle ->
                    _chatFeedback.value = "Username @$handle saved!"
                    onSuccess()
                }
                .onFailure { err ->
                    _chatFeedback.value = err.localizedMessage ?: "Failed to save username"
                }
            _isBusy.value = false
        }
    }

    fun startChatByQuery(query: String, onOpened: () -> Unit = {}) {
        val currentProfile = (profileState.value as? UiState.Success)?.data
        val myLabel = currentProfile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
            ?: googleDisplayName.ifBlank { currentUserId.take(10) }
        val existingChats = (chatsState.value as? UiState.Success)?.data.orEmpty()

        viewModelScope.launch {
            _isBusy.value = true
            repository.startOrOpenChatByQuery(currentUserId, myLabel, query, existingChats)
                .onSuccess { thread ->
                    _selectedChat.value = thread
                    onOpened()
                }
                .onFailure { err ->
                    _chatFeedback.value = err.localizedMessage ?: "Could not find user"
                }
            _isBusy.value = false
        }
    }

    fun sendText(text: String) {
        val chat = _selectedChat.value ?: return
        val senderLabel = resolvedSenderLabel()
        viewModelScope.launch {
            repository.sendMessage(
                userId = currentUserId,
                senderUsername = senderLabel,
                chat = chat,
                type = "TEXT",
                text = text,
            ).onFailure { err ->
                _chatFeedback.value = err.localizedMessage ?: "Failed to send message"
            }
        }
    }

    fun sendPhoto(mediaBase64: String, caption: String = "") {
        val chat = _selectedChat.value ?: return
        val senderLabel = resolvedSenderLabel()
        viewModelScope.launch {
            _isBusy.value = true
            repository.sendMessage(
                userId = currentUserId,
                senderUsername = senderLabel,
                chat = chat,
                type = "PHOTO",
                text = caption,
                mediaBase64 = mediaBase64,
            ).onFailure { err ->
                _chatFeedback.value = err.localizedMessage ?: "Failed to send photo"
            }
            _isBusy.value = false
        }
    }

    fun sendVoice(audioBase64: String, durationSec: Long) {
        val chat = _selectedChat.value ?: return
        val senderLabel = resolvedSenderLabel()
        viewModelScope.launch {
            _isBusy.value = true
            repository.sendMessage(
                userId = currentUserId,
                senderUsername = senderLabel,
                chat = chat,
                type = "VOICE",
                text = "",
                mediaBase64 = audioBase64,
                durationSec = durationSec,
            ).onFailure { err ->
                _chatFeedback.value = err.localizedMessage ?: "Failed to send voice message"
            }
            _isBusy.value = false
        }
    }

    fun startCall(callType: CallType) {
        val chat = _selectedChat.value ?: return
        val callerLabel = resolvedSenderLabel()
        viewModelScope.launch {
            repository.startCall(currentUserId, callerLabel, chat, callType)
                .onFailure { err ->
                    _chatFeedback.value = err.localizedMessage ?: "Failed to start call"
                }
        }
    }

    fun acceptCall(callId: String) {
        viewModelScope.launch {
            repository.updateCallStatus(currentUserId, callId, CallStatus.CONNECTED)
                .onFailure { err ->
                    _chatFeedback.value = err.localizedMessage ?: "Failed to accept call"
                }
        }
    }

    fun declineCall(callId: String) {
        viewModelScope.launch {
            repository.updateCallStatus(currentUserId, callId, CallStatus.DECLINED)
                .onFailure { err ->
                    _chatFeedback.value = err.localizedMessage ?: "Failed to decline call"
                }
        }
    }

    fun endCall(callId: String) {
        viewModelScope.launch {
            repository.updateCallStatus(currentUserId, callId, CallStatus.ENDED)
                .onFailure { err ->
                    _chatFeedback.value = err.localizedMessage ?: "Failed to end call"
                }
        }
    }

    private fun resolvedSenderLabel(): String {
        val profile = (profileState.value as? UiState.Success)?.data
        return profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" }
            ?: googleDisplayName.ifBlank { currentUserId.take(10) }
    }

    private companion object {
        const val TAG = "ChatViewModel"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
