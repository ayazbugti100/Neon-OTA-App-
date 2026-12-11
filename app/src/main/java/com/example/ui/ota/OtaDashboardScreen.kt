package com.example.ui.ota

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChatBubble
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.auth.signOut
import com.example.data.firebase.ChatRepository
import com.example.data.firebase.OtaRepository
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.chat.ChatViewModel
import com.example.ui.chat.NeonChatTab
import com.example.ui.theme.BgWhite
import com.example.ui.theme.CardBorder
import com.example.ui.theme.HeaderBlue
import com.example.ui.theme.NeonOtaTheme
import com.example.ui.theme.SurfaceBlueTint
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.parseHexColorOrDefault
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

enum class OtaTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val hindiLabel: String,
    val englishLabel: String,
) {
    CHAT("tab_chat", Icons.Filled.ChatBubble, Icons.Outlined.ChatBubbleOutline, "चैट", "Chat"),
    HOME("tab_home", Icons.Filled.Home, Icons.Outlined.Home, "OTA लाइव", "OTA Live"),
    OTA_DATA("tab_ota_data", Icons.Filled.Sync, Icons.Outlined.Sync, "OTA डेटा", "OTA Data"),
    SETTINGS("tab_settings", Icons.Filled.Settings, Icons.Outlined.Settings, "सेटिंग", "Settings"),
}

@Composable
fun OtaDashboardScreen(
    currentUserId: String,
    displayName: String = "",
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val otaViewModel: OtaViewModel = viewModel(
        key = "ota_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                OtaViewModel(OtaRepository(db), currentUserId)
            }
        }
    )

    val chatViewModel: ChatViewModel = viewModel(
        key = "chat_$currentUserId",
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                ChatViewModel(ChatRepository(db), currentUserId, displayName)
            }
        }
    )

    val configState by otaViewModel.configState.collectAsStateWithLifecycle()
    val itemsState by otaViewModel.itemsState.collectAsStateWithLifecycle()
    val language by otaViewModel.language.collectAsStateWithLifecycle()
    val isSaving by otaViewModel.isSaving.collectAsStateWithLifecycle()
    val feedbackMessage by otaViewModel.feedbackMessage.collectAsStateWithLifecycle()

    val profileState by chatViewModel.profileState.collectAsStateWithLifecycle()
    val chatsState by chatViewModel.chatsState.collectAsStateWithLifecycle()
    val selectedChat by chatViewModel.selectedChat.collectAsStateWithLifecycle()
    val messagesState by chatViewModel.messagesState.collectAsStateWithLifecycle()
    val callsState by chatViewModel.callsState.collectAsStateWithLifecycle()
    val isChatBusy by chatViewModel.isBusy.collectAsStateWithLifecycle()
    val chatFeedback by chatViewModel.chatFeedback.collectAsStateWithLifecycle()

    val activeConfig = (configState as? UiState.Success)?.data
    val activeBlueAccent = if (activeConfig != null && activeConfig.isSignatureValid) {
        parseHexColorOrDefault(activeConfig.themeColor, HeaderBlue)
    } else {
        HeaderBlue
    }

    var currentTab by rememberSaveable { mutableStateOf(OtaTab.CHAT) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        otaViewModel.clearFeedback()
    }

    LaunchedEffect(chatFeedback) {
        val msg = chatFeedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        chatViewModel.clearFeedback()
    }

    // BackHandler returns to Chat tab from secondary tabs
    BackHandler(enabled = currentTab != OtaTab.CHAT) {
        currentTab = OtaTab.CHAT
    }

    NeonOtaTheme(neonAccent = activeBlueAccent) {
        val blueColor = MaterialTheme.colorScheme.primary
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(BgWhite)
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = BgWhite,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = TextPrimary,
                            contentColor = Color.White,
                            actionColor = SurfaceBlueTint,
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        androidx.compose.foundation.layout.Column {
                            HorizontalDivider(color = CardBorder, thickness = 1.dp)
                            NavigationBar(
                                containerColor = BgWhite,
                                windowInsets = WindowInsets.navigationBars,
                            ) {
                                OtaTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    val label = if (language == OtaLanguage.HINDI) tab.hindiLabel else tab.englishLabel
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = label,
                                            )
                                        },
                                        label = { Text(label) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = blueColor,
                                            selectedTextColor = blueColor,
                                            indicatorColor = SurfaceBlueTint,
                                            unselectedIconColor = TextMuted,
                                            unselectedTextColor = TextMuted,
                                        ),
                                        modifier = Modifier.testTag(tab.tag),
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = BgWhite,
                            modifier = Modifier.fillMaxHeight(),
                        ) {
                            OtaTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                val label = if (language == OtaLanguage.HINDI) tab.hindiLabel else tab.englishLabel
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = label,
                                        )
                                    },
                                    label = { Text(label) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = blueColor,
                                        selectedTextColor = blueColor,
                                        indicatorColor = SurfaceBlueTint,
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                    modifier = Modifier.testTag(tab.tag),
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .widthIn(max = 760.dp)
                        ) {
                            when (currentTab) {
                                OtaTab.CHAT -> NeonChatTab(
                                    currentUserId = currentUserId,
                                    profileState = profileState,
                                    chatsState = chatsState,
                                    selectedChat = selectedChat,
                                    messagesState = messagesState,
                                    callsState = callsState,
                                    language = language,
                                    isBusy = isChatBusy,
                                    otaTitle = activeConfig?.appTitle ?: "Neon Chat",
                                    otaVersion = activeConfig?.version ?: 4L,
                                    isOtaVerified = activeConfig?.isSignatureValid ?: true,
                                    onSaveUsername = { handle, onDone ->
                                        chatViewModel.saveUsername(handle, onDone)
                                    },
                                    onStartChatByQuery = { query ->
                                        chatViewModel.startChatByQuery(query)
                                    },
                                    onSelectChat = { chat ->
                                        chatViewModel.selectChat(chat)
                                    },
                                    onSendText = { text ->
                                        chatViewModel.sendText(text)
                                    },
                                    onSendPhoto = { base64, caption ->
                                        chatViewModel.sendPhoto(base64, caption)
                                    },
                                    onSendVoice = { base64, durSec ->
                                        chatViewModel.sendVoice(base64, durSec)
                                    },
                                    onStartCall = { type ->
                                        chatViewModel.startCall(type)
                                    },
                                    onAcceptCall = { callId ->
                                        chatViewModel.acceptCall(callId)
                                    },
                                    onDeclineCall = { callId ->
                                        chatViewModel.declineCall(callId)
                                    },
                                    onEndCall = { callId ->
                                        chatViewModel.endCall(callId)
                                    },
                                    onShowMessage = { msg ->
                                        scope.launch { snackbarHostState.showSnackbar(msg) }
                                    },
                                )

                                OtaTab.HOME -> OtaHomeTab(
                                    configState = configState,
                                    itemsState = itemsState,
                                    language = language,
                                    onRetrySeed = { otaViewModel.seedIfNeeded() },
                                    onUnlockAndSyncV4 = { otaViewModel.syncOtaBackendNow() },
                                    onNavigateToConsole = { currentTab = OtaTab.OTA_DATA },
                                    onToggleItem = { otaViewModel.toggleItem(it) },
                                    onDeleteItem = { otaViewModel.deleteItem(it) },
                                )

                                OtaTab.OTA_DATA -> OtaConsoleTab(
                                    configState = configState,
                                    itemsState = itemsState,
                                    language = language,
                                    isSaving = isSaving,
                                    onSaveConfig = { otaViewModel.saveConfig(it) },
                                    onSyncOtaBackendNow = { otaViewModel.syncOtaBackendNow() },
                                    onTestUntrustedSig = { otaViewModel.testUntrustedSignature(it) },
                                    onRestoreVerifiedSig = { otaViewModel.restoreVerifiedSignature(it) },
                                    onAddItem = { title, desc, tag, order ->
                                        otaViewModel.addItem(title, desc, tag, order)
                                    },
                                )

                                OtaTab.SETTINGS -> OtaSettingsTab(
                                    user = Firebase.auth.currentUser,
                                    profileState = profileState,
                                    configState = configState,
                                    language = language,
                                    isSavingUsername = isChatBusy,
                                    onSaveUsername = { handle, onDone ->
                                        chatViewModel.saveUsername(handle, onDone)
                                    },
                                    onLanguageChange = { otaViewModel.setLanguage(it) },
                                    onSignOutClick = {
                                        signOut(
                                            credentialManager = credentialManager,
                                            scope = scope,
                                        )
                                    },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
