package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class ChatUserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val username: String = "",
    val displayName: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val participantIds: List<String> = emptyList(),
    val participantLabelA: String = "",
    val participantLabelB: String = "",
    val lastMessage: String = "",
    val lastMessageType: String = "TEXT",
    val lastSenderId: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    fun peerLabel(myUid: String): String {
        if (participantIds.size < 2) return participantLabelB.ifBlank { participantLabelA }
        return if (participantIds[0] == myUid) participantLabelB else participantLabelA
    }

    fun peerUid(myUid: String): String {
        return participantIds.firstOrNull { it != myUid } ?: myUid
    }
}

enum class ChatMessageType {
    TEXT,
    PHOTO,
    VOICE;

    companion object {
        fun fromRaw(raw: String): ChatMessageType {
            return entries.firstOrNull { it.name == raw } ?: TEXT
        }
    }
}

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val senderId: String = "",
    val senderUsername: String = "",
    val participantIds: List<String> = emptyList(),
    val type: String = "TEXT",
    val text: String = "",
    val mediaBase64: String = "",
    val durationSec: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
) {
    val messageType: ChatMessageType
        get() = ChatMessageType.fromRaw(type)
}

enum class CallType {
    VOICE,
    VIDEO;

    companion object {
        fun fromRaw(raw: String): CallType {
            return entries.firstOrNull { it.name == raw } ?: VOICE
        }
    }
}

enum class CallStatus {
    RINGING,
    CONNECTED,
    ENDED,
    DECLINED;

    companion object {
        fun fromRaw(raw: String): CallStatus {
            return entries.firstOrNull { it.name == raw } ?: ENDED
        }
    }
}

@Keep
@IgnoreExtraProperties
data class CallSession(
    @DocumentId val id: String = "",
    val chatId: String = "",
    val callerId: String = "",
    val callerUsername: String = "",
    val calleeId: String = "",
    val participantIds: List<String> = emptyList(),
    val callType: String = "VOICE",
    val status: String = "ENDED",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    val resolvedCallType: CallType
        get() = CallType.fromRaw(callType)

    val resolvedStatus: CallStatus
        get() = CallStatus.fromRaw(status)
}
