package com.example.ui.ota

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.AlternateEmail
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BASE_APP_VERSION
import com.example.data.model.ChatUserProfile
import com.example.data.model.EXPECTED_STUDIO_SIGNATURE
import com.example.data.model.OtaConfig
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.theme.BgWhite
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonMint
import com.example.ui.theme.SurfaceBlueTint
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.google.firebase.auth.FirebaseUser

@Composable
fun OtaSettingsTab(
    user: FirebaseUser?,
    profileState: UiState<ChatUserProfile?>,
    configState: UiState<OtaConfig?>,
    language: OtaLanguage,
    isSavingUsername: Boolean,
    onSaveUsername: (String, () -> Unit) -> Unit,
    onLanguageChange: (OtaLanguage) -> Unit,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current
    val blueAccent = MaterialTheme.colorScheme.primary
    val config = (configState as? UiState.Success)?.data
    val profile = (profileState as? UiState.Success)?.data
    var showUsernameDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(BgWhite)
    ) {
        // Blue Header Bar
        Surface(
            color = blueAccent,
            contentColor = Color.White,
            shadowElevation = 4.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                Text(
                    text = if (language == OtaLanguage.HINDI) "सेटिंग और प्रोफ़ाइल" else "Settings & Profile",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                )
                Text(
                    text = if (language == OtaLanguage.HINDI) {
                        "Google अकाउंट, Username और OTA सुरक्षा जानकारी"
                    } else {
                        "Google account, @username, and OTA security info"
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = Color.White.copy(alpha = 0.88f),
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Account & Username Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BgWhite,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(SurfaceBlueTint),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Person,
                                contentDescription = null,
                                tint = blueAccent,
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = user?.displayName ?: "Google User",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                            )
                            Text(
                                text = user?.email ?: (user?.uid ?: ""),
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextSecondary,
                            )
                            if (profile != null && profile.username.isNotBlank()) {
                                Text(
                                    text = "@${profile.username}",
                                    style = MonoCodeStyle,
                                    color = blueAccent,
                                )
                            }
                        }
                    }

                    OutlinedButton(
                        onClick = { showUsernameDialog = true },
                        border = BorderStroke(1.dp, blueAccent.copy(alpha = 0.45f)),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("settings_add_username_button"),
                    ) {
                        Icon(Icons.Filled.AlternateEmail, contentDescription = null, tint = blueAccent)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (profile != null && profile.username.isNotBlank()) {
                                if (language == OtaLanguage.HINDI) "Username बदलें (@${profile.username})" else "Change Username (@${profile.username})"
                            } else {
                                "Add Username"
                            },
                            color = blueAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    }

                    Button(
                        onClick = onSignOutClick,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ErrorCrimson.copy(alpha = 0.12f),
                            contentColor = ErrorCrimson,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (language == OtaLanguage.HINDI) "साइन आउट करें" else "Sign Out",
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Language Toggle Card
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = BgWhite,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Language, contentDescription = null, tint = blueAccent)
                        Text(
                            text = if (language == OtaLanguage.HINDI) "भाषा / Language" else "Language / भाषा",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = language == OtaLanguage.HINDI,
                            onClick = { onLanguageChange(OtaLanguage.HINDI) },
                            label = { Text("हिन्दी") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = blueAccent,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.testTag("lang_hindi_chip"),
                        )
                        FilterChip(
                            selected = language == OtaLanguage.ENGLISH,
                            onClick = { onLanguageChange(OtaLanguage.ENGLISH) },
                            label = { Text("English") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = blueAccent,
                                selectedLabelColor = Color.White,
                            ),
                            modifier = Modifier.testTag("lang_english_chip"),
                        )
                    }
                }
            }

            // OTA Security Policy Diagnostics
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = SurfaceSoft,
                border = BorderStroke(1.dp, CardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(Icons.Filled.Security, contentDescription = null, tint = NeonMint)
                        Text(
                            text = if (language == OtaLanguage.HINDI) {
                                "OTA सुरक्षा व डेटाबेस जानकारी"
                            } else {
                                "OTA Security & Backend Info"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }

                    DiagnosticRow("Base App Version", "v$BASE_APP_VERSION")
                    DiagnosticRow("Live Remote Version", "v${config?.version ?: "-"}")
                    DiagnosticRow("Provider / Studio", "${config?.provider ?: "Google"} (${config?.source ?: "Google AI Studio"})")
                    DiagnosticRow("Sync Channel", config?.syncChannel ?: "firebase-realtime-ota")
                    DiagnosticRow("Expected Signature", EXPECTED_STUDIO_SIGNATURE)
                    DiagnosticRow(
                        "Active Signature Status",
                        if (config?.isSignatureValid == true) "VERIFIED (fromGoogle=true)" else "SIGNATURE MISMATCH"
                    )
                    DiagnosticRow(
                        "Firestore DB ID",
                        context.getString(R.string.firestore_database_id)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showUsernameDialog) {
        var usernameInput by remember(profile?.username) { mutableStateOf(profile?.username ?: "") }
        AlertDialog(
            onDismissRequest = { showUsernameDialog = false },
            containerColor = BgWhite,
            title = {
                Text(
                    text = if (language == OtaLanguage.HINDI) "Add Username" else "Add Username",
                    color = TextPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "3–24 अक्षर (a-z, 0-9, _)"
                        } else {
                            "Choose 3–24 lowercase characters (a-z, 0-9, _)."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    OutlinedTextField(
                        value = usernameInput,
                        onValueChange = { if (it.length <= 25) usernameInput = it },
                        prefix = { Text("@") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth().testTag("settings_input_username"),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onSaveUsername(usernameInput) { showUsernameDialog = false }
                    },
                    enabled = usernameInput.isNotBlank() && !isSavingUsername,
                    colors = ButtonDefaults.buttonColors(containerColor = blueAccent),
                    modifier = Modifier.testTag("settings_save_username_button"),
                ) {
                    Text(if (language == OtaLanguage.HINDI) "सेव करें" else "Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { showUsernameDialog = false }) {
                    Text(if (language == OtaLanguage.HINDI) "रद्द करें" else "Cancel")
                }
            },
        )
    }
}

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextMuted)
        Text(text = value, style = MonoCodeStyle, color = TextPrimary)
    }
}
