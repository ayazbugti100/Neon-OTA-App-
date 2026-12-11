package com.example.ui.chat

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CallEnd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.VideocamOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.media.MediaUtils
import com.example.data.media.VoiceNotePlayer
import com.example.data.media.VoiceNoteRecorder
import com.example.data.model.CallSession
import com.example.data.model.CallStatus
import com.example.data.model.CallType
import com.example.data.model.ChatMessage
import com.example.data.model.ChatMessageType
import com.example.data.model.ChatThread
import com.example.data.model.ChatUserProfile
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.theme.BgWhite
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.HeaderBlue
import com.example.ui.theme.HeaderBlueDeep
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonMint
import com.example.ui.theme.SurfaceBlueTint
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun NeonChatTab(
    currentUserId: String,
    profileState: UiState<ChatUserProfile?>,
    chatsState: UiState<List<ChatThread>>,
    selectedChat: ChatThread?,
    messagesState: UiState<List<ChatMessage>>,
    callsState: UiState<List<CallSession>>,
    language: OtaLanguage,
    isBusy: Boolean,
    otaTitle: String,
    otaVersion: Long,
    isOtaVerified: Boolean,
    onSaveUsername: (String, () -> Unit) -> Unit,
    onStartChatByQuery: (String) -> Unit,
    onSelectChat: (ChatThread?) -> Unit,
    onSendText: (String) -> Unit,
    onSendPhoto: (String, String) -> Unit,
    onSendVoice: (String, Long) -> Unit,
    onStartCall: (CallType) -> Unit,
    onAcceptCall: (String) -> Unit,
    onDeclineCall: (String) -> Unit,
    onEndCall: (String) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val blueHeader = MaterialTheme.colorScheme.primary
    val profile = (profileState as? UiState.Success)?.data
    val activeCalls = (callsState as? UiState.Success)?.data.orEmpty()
    val liveCall = activeCalls.firstOrNull {
        it.resolvedStatus == CallStatus.RINGING || it.resolvedStatus == CallStatus.CONNECTED
    }

    var showUsernameDialog by remember { mutableStateOf(false) }

    BackHandler(enabled = selectedChat != null) {
        onSelectChat(null)
    }

    Box(modifier = Modifier.fillMaxSize().background(BgWhite)) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Blue Header Bar
            Surface(
                color = blueHeader,
                contentColor = Color.White,
                shadowElevation = 4.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                if (selectedChat == null) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = otaTitle.ifBlank { "Neon Chat" },
                                style = MaterialTheme.typography.titleLarge,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = if (profile != null && profile.username.isNotBlank()) {
                                    "@${profile.username} • ${if (isOtaVerified) "OTA v$otaVersion" else "Unverified"}"
                                } else {
                                    if (language == OtaLanguage.HINDI) "अपना यूज़रनेम जोड़ें" else "Add your username"
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.88f),
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.18f),
                            modifier = Modifier
                                .clickable { showUsernameDialog = true }
                                .testTag("header_add_username_button"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.AlternateEmail,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(15.dp),
                                )
                                Text(
                                    text = if (profile != null && profile.username.isNotBlank()) {
                                        "@${profile.username}"
                                    } else {
                                        "Add Username"
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White,
                                )
                            }
                        }
                    }
                } else {
                    // Conversation Blue Header with Voice & Video Call controls
                    ConversationBlueHeader(
                        peerLabel = selectedChat.peerLabel(currentUserId),
                        onBack = { onSelectChat(null) },
                        onVoiceCall = { onStartCall(CallType.VOICE) },
                        onVideoCall = { onStartCall(CallType.VIDEO) },
                    )
                }
            }

            if (selectedChat == null) {
                ChatInboxView(
                    currentUserId = currentUserId,
                    profile = profile,
                    chatsState = chatsState,
                    language = language,
                    isBusy = isBusy,
                    blueAccent = blueHeader,
                    onOpenAddUsername = { showUsernameDialog = true },
                    onStartChatByQuery = onStartChatByQuery,
                    onSelectChat = onSelectChat,
                    onCopyMyId = {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clipText = profile?.username?.takeIf { it.isNotBlank() }?.let { "@$it" } ?: currentUserId
                        cm.setPrimaryClip(ClipData.newPlainText("Neon Chat ID", clipText))
                        onShowMessage("Copied: $clipText")
                    },
                )
            } else {
                ChatConversationView(
                    currentUserId = currentUserId,
                    chat = selectedChat,
                    messagesState = messagesState,
                    language = language,
                    isBusy = isBusy,
                    blueAccent = blueHeader,
                    onSendText = onSendText,
                    onSendPhoto = onSendPhoto,
                    onSendVoice = onSendVoice,
                    onShowMessage = onShowMessage,
                )
            }
        }

        // Live Voice / Video Call Signaling Overlay
        if (liveCall != null) {
            LiveCallOverlay(
                call = liveCall,
                myUid = currentUserId,
                onAccept = { onAcceptCall(liveCall.id) },
                onDecline = { onDeclineCall(liveCall.id) },
                onEnd = { onEndCall(liveCall.id) },
                onShowMessage = onShowMessage,
            )
        }
    }

    if (showUsernameDialog) {
        AddUsernameDialog(
            initialUsername = profile?.username ?: "",
            language = language,
            isBusy = isBusy,
            blueAccent = blueHeader,
            onDismiss = { showUsernameDialog = false },
            onSave = { handle ->
                onSaveUsername(handle) { showUsernameDialog = false }
            },
        )
    }
}

@Composable
private fun ConversationBlueHeader(
    peerLabel: String,
    onBack: () -> Unit,
    onVoiceCall: () -> Unit,
    onVideoCall: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.testTag("chat_back_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White,
                )
            }
            Column {
                Text(
                    text = peerLabel,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Live Device Sync",
                    style = MaterialTheme.typography.labelSmall,
                    color = Color(0xFFBFDBFE),
                )
            }
        }

        Row {
            IconButton(
                onClick = onVoiceCall,
                modifier = Modifier.testTag("voice_call_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Call,
                    contentDescription = stringResource(R.string.cd_voice_call),
                    tint = Color.White,
                )
            }
            IconButton(
                onClick = onVideoCall,
                modifier = Modifier.testTag("video_call_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Videocam,
                    contentDescription = stringResource(R.string.cd_video_call),
                    tint = Color.White,
                )
            }
        }
    }
}

@Composable
private fun ChatInboxView(
    currentUserId: String,
    profile: ChatUserProfile?,
    chatsState: UiState<List<ChatThread>>,
    language: OtaLanguage,
    isBusy: Boolean,
    blueAccent: Color,
    onOpenAddUsername: () -> Unit,
    onStartChatByQuery: (String) -> Unit,
    onSelectChat: (ChatThread) -> Unit,
    onCopyMyId: () -> Unit,
) {
    var peerQuery by remember { mutableStateOf("") }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("chat_inbox_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        // Add Username Prompt Card if missing
        if (profile == null || profile.username.isBlank()) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = SurfaceBlueTint,
                    border = BorderStroke(1.dp, blueAccent.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = null, tint = blueAccent)
                            Text(
                                text = if (language == OtaLanguage.HINDI) {
                                    "Add Username — अपना यूज़रनेम सेट करें"
                                } else {
                                    "Add Username to Chat"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                        }
                        Text(
                            text = if (language == OtaLanguage.HINDI) {
                                "ताकि दूसरा मोबाइल यूज़र आपके @username या ID से आपको लाइव मैसेज और कॉल कर सके।"
                            } else {
                                "Claim a unique @username so friends on other phones can chat & call you."
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                        Button(
                            onClick = onOpenAddUsername,
                            colors = ButtonDefaults.buttonColors(containerColor = blueAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.testTag("inbox_add_username_button"),
                        ) {
                            Text("Add Username", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // My ID / Share Handle Card
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = SurfaceSoft,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (language == OtaLanguage.HINDI) "मेरी Chat ID / Username" else "My Chat ID / Username",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextMuted,
                        )
                        Text(
                            text = if (profile != null && profile.username.isNotBlank()) {
                                "@${profile.username}  (${currentUserId.take(8)}…)"
                            } else {
                                currentUserId
                            },
                            style = MonoCodeStyle,
                            color = TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onCopyMyId,
                        modifier = Modifier.testTag("copy_my_id_button"),
                    ) {
                        Icon(Icons.Filled.ContentCopy, contentDescription = "Copy ID", tint = blueAccent)
                    }
                }
            }
        }

        // Start Chat by @username or UID
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = BgWhite,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "Username या ID से नई चैट शुरू करें"
                        } else {
                            "Chat by @username or User ID"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = peerQuery,
                            onValueChange = { peerQuery = it },
                            placeholder = { Text("@username or UID") },
                            singleLine = true,
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = blueAccent,
                                unfocusedBorderColor = CardBorder,
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("input_chat_peer_query"),
                        )
                        Button(
                            onClick = {
                                onStartChatByQuery(peerQuery)
                                peerQuery = ""
                            },
                            enabled = peerQuery.isNotBlank() && !isBusy,
                            colors = ButtonDefaults.buttonColors(containerColor = blueAccent),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .height(52.dp)
                                .testTag("start_chat_button"),
                        ) {
                            Text(if (language == OtaLanguage.HINDI) "खोलें" else "Open", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Chats List
        item {
            Text(
                text = if (language == OtaLanguage.HINDI) "लाइव चैट्स" else "Live Conversations",
                style = MaterialTheme.typography.titleMedium,
                color = TextPrimary,
            )
        }

        when (chatsState) {
            is UiState.Loading -> {
                item {
                    Box(modifier = Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = blueAccent)
                    }
                }
            }

            is UiState.Error -> {
                item {
                    Text(text = chatsState.message, color = ErrorCrimson, style = MaterialTheme.typography.bodyMedium)
                }
            }

            is UiState.Success -> {
                val chats = chatsState.data
                if (chats.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceSoft,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ChatBubbleOutline,
                                    contentDescription = null,
                                    tint = blueAccent,
                                    modifier = Modifier.size(34.dp),
                                )
                                Text(
                                    text = if (language == OtaLanguage.HINDI) {
                                        "अभी कोई चैट नहीं है — ऊपर @username डालें या अपनी ID टेस्ट करें।"
                                    } else {
                                        "No chats yet. Enter a @username or user ID above to start!"
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(chats, key = { it.id }) { thread ->
                        val peer = thread.peerLabel(currentUserId)
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = BgWhite,
                            border = BorderStroke(1.dp, CardBorder),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectChat(thread) }
                                .testTag("chat_thread_${thread.id}"),
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(SurfaceBlueTint),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = peer.removePrefix("@").take(1).uppercase(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = blueAccent,
                                        fontWeight = FontWeight.Bold,
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = peer,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = thread.lastMessage.ifBlank { "Tap to chat" },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ChatConversationView(
    currentUserId: String,
    chat: ChatThread,
    messagesState: UiState<List<ChatMessage>>,
    language: OtaLanguage,
    isBusy: Boolean,
    blueAccent: Color,
    onSendText: (String) -> Unit,
    onSendPhoto: (String, String) -> Unit,
    onSendVoice: (String, Long) -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var draftText by remember { mutableStateOf("") }
    var isRecording by remember { mutableStateOf(false) }
    var playingMessageId by remember { mutableStateOf<String?>(null) }
    var zoomedBitmap by remember { mutableStateOf<android.graphics.Bitmap?>(null) }

    val voiceRecorder = remember(context) { VoiceNoteRecorder(context) }
    val voicePlayer = remember(context) { VoiceNotePlayer(context) }

    DisposableEffect(Unit) {
        onDispose {
            voiceRecorder.cancelRecording()
            voicePlayer.stop()
        }
    }

    // Zero-permission Photo Picker (Play Policy compliant)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val base64 = withContext(Dispatchers.IO) {
                    MediaUtils.compressPickedImageToBase64(context, uri)
                }
                if (base64 != null) {
                    onSendPhoto(base64, draftText)
                    draftText = ""
                } else {
                    onShowMessage("Image too large or unsupported format")
                }
            }
        }
    }

    // Runtime RECORD_AUDIO permission launcher for Voice Messages
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            if (voiceRecorder.startRecording()) {
                isRecording = true
            } else {
                onShowMessage("Unable to start microphone recorder")
            }
        } else {
            onShowMessage("Microphone permission needed for voice messages")
        }
    }

    val messages = (messagesState as? UiState.Success)?.data.orEmpty()
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(SurfaceSoft)) {
        // Message List
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (messagesState) {
                is UiState.Loading -> {
                    CircularProgressIndicator(
                        color = blueAccent,
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                is UiState.Error -> {
                    Text(
                        text = messagesState.message,
                        color = ErrorCrimson,
                        modifier = Modifier.align(Alignment.Center).padding(16.dp),
                    )
                }

                is UiState.Success -> {
                    if (messages.isEmpty()) {
                        Column(
                            modifier = Modifier.align(Alignment.Center).padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = if (language == OtaLanguage.HINDI) {
                                    "'Hi' भेजकर लाइव चैट शुरू करें!"
                                } else {
                                    "Send 'Hi' to start live syncing!"
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = TextSecondary,
                            )
                            Button(
                                onClick = { onSendText("Hi") },
                                colors = ButtonDefaults.buttonColors(containerColor = blueAccent),
                                modifier = Modifier.testTag("quick_hi_empty_button"),
                            ) {
                                Text("Send Hi 👋")
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            contentPadding = PaddingValues(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxSize().testTag("chat_messages_list"),
                        ) {
                            items(messages, key = { it.id }) { msg ->
                                val isMine = msg.senderId == currentUserId
                                ChatBubbleItem(
                                    message = msg,
                                    isMine = isMine,
                                    isPlaying = playingMessageId == msg.id,
                                    blueAccent = blueAccent,
                                    onImageClick = { bmp -> zoomedBitmap = bmp },
                                    onToggleVoice = {
                                        if (playingMessageId == msg.id) {
                                            voicePlayer.stop()
                                            playingMessageId = null
                                        } else {
                                            playingMessageId = msg.id
                                            voicePlayer.playBase64(msg.mediaBase64) {
                                                playingMessageId = null
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick "Hi" bar + Input Composer
        Surface(
            color = BgWhite,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, CardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp)) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 6.dp),
                ) {
                    FilterChip(
                        selected = false,
                        onClick = { onSendText("Hi") },
                        label = { Text("Hi 👋") },
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = SurfaceBlueTint,
                            labelColor = blueAccent,
                        ),
                        modifier = Modifier.testTag("quick_hi_chip"),
                    )
                    if (isRecording) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ErrorCrimson.copy(alpha = 0.12f),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                                Text("Recording voice… tap stop to send", style = MaterialTheme.typography.labelSmall, color = ErrorCrimson)
                            }
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    IconButton(
                        onClick = {
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                        enabled = !isBusy,
                        modifier = Modifier.testTag("attach_photo_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AddPhotoAlternate,
                            contentDescription = stringResource(R.string.cd_attach_photo),
                            tint = blueAccent,
                        )
                    }

                    IconButton(
                        onClick = {
                            if (isRecording) {
                                isRecording = false
                                val encoded = voiceRecorder.stopAndEncode()
                                if (encoded != null) {
                                    onSendVoice(encoded.first, encoded.second)
                                } else {
                                    onShowMessage("Voice clip could not be saved")
                                }
                            } else {
                                val hasMic = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasMic) {
                                    if (voiceRecorder.startRecording()) {
                                        isRecording = true
                                    } else {
                                        onShowMessage("Microphone unavailable")
                                    }
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        },
                        modifier = Modifier.testTag("record_voice_button"),
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Filled.Stop else Icons.Filled.Mic,
                            contentDescription = stringResource(R.string.cd_record_voice),
                            tint = if (isRecording) ErrorCrimson else blueAccent,
                        )
                    }

                    OutlinedTextField(
                        value = draftText,
                        onValueChange = { if (it.length <= 1000) draftText = it },
                        placeholder = {
                            Text(if (language == OtaLanguage.HINDI) "मैसेज लिखें…" else "Message…")
                        },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = blueAccent,
                            unfocusedBorderColor = CardBorder,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_message_input"),
                    )

                    IconButton(
                        onClick = {
                            val textToSend = draftText.trim()
                            if (textToSend.isNotEmpty()) {
                                onSendText(textToSend)
                                draftText = ""
                            }
                        },
                        enabled = draftText.isNotBlank() && !isBusy,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(if (draftText.isNotBlank()) blueAccent else SurfaceSoft)
                            .testTag("send_message_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = stringResource(R.string.cd_send_message),
                            tint = if (draftText.isNotBlank()) Color.White else TextMuted,
                        )
                    }
                }
            }
        }
    }

    if (zoomedBitmap != null) {
        AlertDialog(
            onDismissRequest = { zoomedBitmap = null },
            containerColor = BgWhite,
            confirmButton = {
                TextButton(onClick = { zoomedBitmap = null }) { Text("Close") }
            },
            text = {
                Image(
                    bitmap = zoomedBitmap!!.asImageBitmap(),
                    contentDescription = "Photo preview",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxWidth().height(340.dp),
                )
            },
        )
    }
}

@Composable
private fun ChatBubbleItem(
    message: ChatMessage,
    isMine: Boolean,
    isPlaying: Boolean,
    blueAccent: Color,
    onImageClick: (android.graphics.Bitmap) -> Unit,
    onToggleVoice: () -> Unit,
) {
    val bubbleColor = if (isMine) blueAccent else BgWhite
    val textColor = if (isMine) Color.White else TextPrimary
    val alignment = if (isMine) Alignment.CenterEnd else Alignment.CenterStart

    Box(modifier = Modifier.fillMaxWidth()) {
        Surface(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMine) 16.dp else 4.dp,
                bottomEnd = if (isMine) 4.dp else 16.dp,
            ),
            color = bubbleColor,
            border = if (isMine) null else BorderStroke(1.dp, CardBorder),
            modifier = Modifier
                .align(alignment)
                .widthIn(max = 290.dp)
                .testTag("message_bubble_${message.id}"),
        ) {
            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (!isMine) {
                    Text(
                        text = message.senderUsername,
                        style = MaterialTheme.typography.labelSmall,
                        color = blueAccent,
                    )
                }

                when (message.messageType) {
                    ChatMessageType.PHOTO -> {
                        val bitmap = remember(message.mediaBase64) {
                            MediaUtils.decodeBase64ToBitmap(message.mediaBase64)
                        }
                        if (bitmap != null) {
                            Image(
                                bitmap = bitmap.asImageBitmap(),
                                contentDescription = "Shared photo",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(180.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { onImageClick(bitmap) },
                            )
                        }
                        if (message.text.isNotBlank()) {
                            Text(text = message.text, style = MaterialTheme.typography.bodyLarge, color = textColor)
                        }
                    }

                    ChatMessageType.VOICE -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.clickable { onToggleVoice() },
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(if (isMine) Color.White.copy(alpha = 0.22f) else SurfaceBlueTint),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = "Play voice message",
                                    tint = if (isMine) Color.White else blueAccent,
                                )
                            }
                            Column {
                                Text(
                                    text = if (isPlaying) "Playing Voice…" else "Voice Message",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = textColor,
                                )
                                Text(
                                    text = "${message.durationSec}s",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isMine) Color.White.copy(alpha = 0.8f) else TextMuted,
                                )
                            }
                        }
                    }

                    ChatMessageType.TEXT -> {
                        Text(
                            text = message.text,
                            style = MaterialTheme.typography.bodyLarge,
                            color = textColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCallOverlay(
    call: CallSession,
    myUid: String,
    onAccept: () -> Unit,
    onDecline: () -> Unit,
    onEnd: () -> Unit,
    onShowMessage: (String) -> Unit,
) {
    val context = LocalContext.current
    val isIncoming = call.calleeId == myUid && call.resolvedStatus == CallStatus.RINGING
    val isVideo = call.resolvedCallType == CallType.VIDEO
    var isMuted by remember { mutableStateOf(false) }
    var isSpeaker by remember { mutableStateOf(isVideo) }
    var isCameraOn by remember { mutableStateOf(isVideo) }
    var elapsedSeconds by remember { mutableLongStateOf(0L) }

    val callPermsLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { perms ->
        val micOk = perms[Manifest.permission.RECORD_AUDIO] == true
        if (micOk) {
            onAccept()
        } else {
            onShowMessage("Audio permission required for calls")
        }
    }

    LaunchedEffect(call.id, call.status) {
        if (call.resolvedStatus == CallStatus.CONNECTED) {
            while (true) {
                delay(1000L)
                elapsedSeconds += 1L
            }
        } else {
            elapsedSeconds = 0L
        }
    }

    Surface(
        color = HeaderBlueDeep,
        contentColor = Color.White,
        modifier = Modifier
            .fillMaxSize()
            .testTag("live_call_overlay"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Spacer(modifier = Modifier.height(24.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.16f),
                ) {
                    Text(
                        text = if (isVideo) "NEON VIDEO CALL" else "NEON VOICE CALL",
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }

                Spacer(modifier = Modifier.height(20.dp))

                Box(
                    modifier = Modifier
                        .size(110.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (isVideo && isCameraOn) Icons.Filled.Videocam else Icons.Filled.Call,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(48.dp),
                    )
                }

                Text(
                    text = if (call.callerId == myUid) "Calling..." else call.callerUsername,
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                )

                Text(
                    text = when (call.resolvedStatus) {
                        CallStatus.RINGING -> if (isIncoming) "Incoming call…" else "Ringing…"
                        CallStatus.CONNECTED -> {
                            val mins = elapsedSeconds / 60
                            val secs = elapsedSeconds % 60
                            "Connected • %02d:%02d".format(mins, secs)
                        }
                        else -> call.status
                    },
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color(0xFFBFDBFE),
                )
            }

            if (isIncoming) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(32.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(bottom = 24.dp),
                ) {
                    Button(
                        onClick = onDecline,
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("decline_call_button"),
                    ) {
                        Icon(Icons.Filled.CallEnd, contentDescription = "Decline", tint = Color.White)
                    }

                    Button(
                        onClick = {
                            val needed = if (isVideo) {
                                arrayOf(Manifest.permission.RECORD_AUDIO, Manifest.permission.CAMERA)
                            } else {
                                arrayOf(Manifest.permission.RECORD_AUDIO)
                            }
                            val allGranted = needed.all {
                                ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
                            }
                            if (allGranted) onAccept() else callPermsLauncher.launch(needed)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = NeonMint),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("accept_call_button"),
                    ) {
                        Icon(Icons.Filled.Call, contentDescription = "Accept", tint = Color.White)
                    }
                }
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.padding(bottom = 24.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(20.dp)) {
                        OutlinedButton(
                            onClick = { isMuted = !isMuted },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = CircleShape,
                            modifier = Modifier.size(58.dp),
                        ) {
                            Icon(
                                imageVector = if (isMuted) Icons.Filled.MicOff else Icons.Filled.Mic,
                                contentDescription = "Mute",
                                tint = Color.White,
                            )
                        }
                        OutlinedButton(
                            onClick = { isSpeaker = !isSpeaker },
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                            shape = CircleShape,
                            modifier = Modifier.size(58.dp),
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.VolumeUp,
                                contentDescription = "Speaker",
                                tint = if (isSpeaker) Color(0xFF86EFAC) else Color.White,
                            )
                        }
                        if (isVideo) {
                            OutlinedButton(
                                onClick = { isCameraOn = !isCameraOn },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                                shape = CircleShape,
                                modifier = Modifier.size(58.dp),
                            ) {
                                Icon(
                                    imageVector = if (isCameraOn) Icons.Filled.Videocam else Icons.Filled.VideocamOff,
                                    contentDescription = "Camera",
                                    tint = Color.White,
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onEnd,
                        colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                        shape = CircleShape,
                        modifier = Modifier
                            .size(72.dp)
                            .testTag("end_call_button"),
                    ) {
                        Icon(Icons.Filled.CallEnd, contentDescription = "End call", tint = Color.White)
                    }
                }
            }
        }
    }
}

@Composable
private fun AddUsernameDialog(
    initialUsername: String,
    language: OtaLanguage,
    isBusy: Boolean,
    blueAccent: Color,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var handle by remember { mutableStateOf(initialUsername) }
    val clean = handle.trim().removePrefix("@").lowercase()
    val valid = clean.matches(Regex("^[a-z0-9_]{3,24}$"))

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgWhite,
        title = {
            Text(
                text = if (language == OtaLanguage.HINDI) "Add Username" else "Add Username",
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (language == OtaLanguage.HINDI) {
                        "3–24 अक्षर (a-z, 0-9, _) चुनें। इसी यूज़रनेम से दूसरे मोबाइल पर चैट और कॉल होगी।"
                    } else {
                        "Choose 3–24 lowercase letters, numbers, or underscores."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                OutlinedTextField(
                    value = handle,
                    onValueChange = { if (it.length <= 25) handle = it },
                    label = { Text("@username") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = blueAccent,
                        unfocusedBorderColor = CardBorder,
                    ),
                    modifier = Modifier.testTag("dialog_username_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onSave(handle) },
                enabled = valid && !isBusy,
                colors = ButtonDefaults.buttonColors(containerColor = blueAccent),
                modifier = Modifier.testTag("dialog_save_username_button"),
            ) {
                Text(if (language == OtaLanguage.HINDI) "सेव करें" else "Save", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == OtaLanguage.HINDI) "बंद करें" else "Cancel", color = TextSecondary)
            }
        },
    )
}
