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
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.BASE_APP_VERSION
import com.example.data.model.EXPECTED_STUDIO_SIGNATURE
import com.example.data.model.OtaConfig
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary
import com.google.firebase.auth.FirebaseUser

@Composable
fun OtaSettingsTab(
    user: FirebaseUser?,
    configState: UiState<OtaConfig?>,
    language: OtaLanguage,
    onLanguageChange: (OtaLanguage) -> Unit,
    onSignOutClick: () -> Unit,
) {
    val context = LocalContext.current
    val neonColor = MaterialTheme.colorScheme.primary
    val config = (configState as? UiState.Success)?.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        // Account Card
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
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
                            .background(neonColor.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Person,
                            contentDescription = null,
                            tint = neonColor,
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = user?.displayName ?: "Authenticated User",
                            style = MaterialTheme.typography.titleMedium,
                            color = Color.White,
                        )
                        Text(
                            text = user?.email ?: (user?.uid ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = TextSecondary,
                        )
                    }
                }

                Button(
                    onClick = onSignOutClick,
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorCrimson.copy(alpha = 0.16f),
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
            color = SurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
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
                    Icon(Icons.Filled.Language, contentDescription = null, tint = neonColor)
                    Text(
                        text = if (language == OtaLanguage.HINDI) "भाषा / Language" else "Language / भाषा",
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    FilterChip(
                        selected = language == OtaLanguage.HINDI,
                        onClick = { onLanguageChange(OtaLanguage.HINDI) },
                        label = { Text("हिन्दी") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = neonColor,
                            selectedLabelColor = ObsidianBg,
                        ),
                        modifier = Modifier.testTag("lang_hindi_chip"),
                    )
                    FilterChip(
                        selected = language == OtaLanguage.ENGLISH,
                        onClick = { onLanguageChange(OtaLanguage.ENGLISH) },
                        label = { Text("English") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = neonColor,
                            selectedLabelColor = ObsidianBg,
                        ),
                        modifier = Modifier.testTag("lang_english_chip"),
                    )
                }
            }
        }

        // OTA Security Policy Diagnostics
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceDark,
            border = BorderStroke(1.dp, GlassBorder),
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
                        color = Color.White,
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

@Composable
private fun DiagnosticRow(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(text = label, style = MaterialTheme.typography.labelLarge, color = TextMuted)
        Text(text = value, style = MonoCodeStyle, color = TextSecondary)
    }
}
