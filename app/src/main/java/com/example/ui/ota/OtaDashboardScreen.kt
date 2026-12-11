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
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sync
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
import androidx.compose.ui.graphics.Brush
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
import com.example.data.firebase.OtaRepository
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.theme.NeonCyan
import com.example.ui.theme.NeonOtaTheme
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.parseHexColorOrDefault
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

enum class OtaTab(
    val tag: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val hindiLabel: String,
    val englishLabel: String,
) {
    HOME("tab_home", Icons.Filled.Home, Icons.Outlined.Home, "होम", "Home"),
    OTA_DATA("tab_ota_data", Icons.Filled.Sync, Icons.Outlined.Sync, "OTA डेटा", "OTA Data"),
    SETTINGS("tab_settings", Icons.Filled.Settings, Icons.Outlined.Settings, "सेटिंग", "Settings"),
}

@Composable
fun OtaDashboardScreen(
    currentUserId: String,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: OtaViewModel = viewModel(
        key = currentUserId,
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

    val configState by viewModel.configState.collectAsStateWithLifecycle()
    val itemsState by viewModel.itemsState.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val isSaving by viewModel.isSaving.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()

    val activeConfig = (configState as? UiState.Success)?.data
    val activeNeonAccent = if (activeConfig != null && activeConfig.isSignatureValid) {
        parseHexColorOrDefault(activeConfig.themeColor, NeonCyan)
    } else {
        NeonCyan
    }

    var currentTab by rememberSaveable { mutableStateOf(OtaTab.HOME) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    // BackHandler returns to Home tab from secondary tabs
    BackHandler(enabled = currentTab != OtaTab.HOME) {
        currentTab = OtaTab.HOME
    }

    NeonOtaTheme(neonAccent = activeNeonAccent) {
        val neonColor = MaterialTheme.colorScheme.primary
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .background(
                    Brush.radialGradient(
                        colors = listOf(neonColor.copy(alpha = 0.14f), Color.Transparent),
                        radius = 1100f,
                    )
                )
        ) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = {
                    SnackbarHost(hostState = snackbarHostState) { data ->
                        Snackbar(
                            snackbarData = data,
                            containerColor = SurfaceElevated,
                            contentColor = Color.White,
                            actionColor = neonColor,
                        )
                    }
                },
                bottomBar = {
                    if (!useRail) {
                        NavigationBar(
                            containerColor = SurfaceDark.copy(alpha = 0.96f),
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
                                        selectedIconColor = neonColor,
                                        selectedTextColor = neonColor,
                                        indicatorColor = neonColor.copy(alpha = 0.16f),
                                        unselectedIconColor = TextMuted,
                                        unselectedTextColor = TextMuted,
                                    ),
                                    modifier = Modifier.testTag(tab.tag),
                                )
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
                            containerColor = SurfaceDark.copy(alpha = 0.96f),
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
                                        selectedIconColor = neonColor,
                                        selectedTextColor = neonColor,
                                        indicatorColor = neonColor.copy(alpha = 0.16f),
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
                                OtaTab.HOME -> OtaHomeTab(
                                    configState = configState,
                                    itemsState = itemsState,
                                    language = language,
                                    onRetrySeed = { viewModel.seedIfNeeded() },
                                    onNavigateToConsole = { currentTab = OtaTab.OTA_DATA },
                                    onToggleItem = { viewModel.toggleItem(it) },
                                    onDeleteItem = { viewModel.deleteItem(it) },
                                )

                                OtaTab.OTA_DATA -> OtaConsoleTab(
                                    configState = configState,
                                    itemsState = itemsState,
                                    language = language,
                                    isSaving = isSaving,
                                    onSaveConfig = { viewModel.saveConfig(it) },
                                    onSyncOtaBackendNow = { viewModel.syncOtaBackendNow() },
                                    onTestUntrustedSig = { viewModel.testUntrustedSignature(it) },
                                    onRestoreVerifiedSig = { viewModel.restoreVerifiedSignature(it) },
                                    onAddItem = { title, desc, tag, order ->
                                        viewModel.addItem(title, desc, tag, order)
                                    },
                                )

                                OtaTab.SETTINGS -> OtaSettingsTab(
                                    user = Firebase.auth.currentUser,
                                    configState = configState,
                                    language = language,
                                    onLanguageChange = { viewModel.setLanguage(it) },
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
