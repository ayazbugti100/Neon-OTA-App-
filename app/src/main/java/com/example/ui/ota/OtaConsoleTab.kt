package com.example.ui.ota

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.EXPECTED_STUDIO_SIGNATURE
import com.example.data.model.OtaConfig
import com.example.data.model.OtaItem
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.theme.BgWhite
import com.example.ui.theme.CardBorder
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonMint
import com.example.ui.theme.NeonPresetColors
import com.example.ui.theme.SurfaceBlueTint
import com.example.ui.theme.SurfaceSoft
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.parseHexColorOrDefault
import org.json.JSONObject

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OtaConsoleTab(
    configState: UiState<OtaConfig?>,
    itemsState: UiState<List<OtaItem>>,
    language: OtaLanguage,
    isSaving: Boolean,
    onSaveConfig: (OtaConfig) -> Unit,
    onSyncOtaBackendNow: () -> Unit,
    onTestUntrustedSig: (OtaConfig) -> Unit,
    onRestoreVerifiedSig: (OtaConfig) -> Unit,
    onAddItem: (title: String, desc: String, tag: String, nextOrder: Long) -> Unit,
) {
    val blueAccent = MaterialTheme.colorScheme.primary
    val currentConfig = (configState as? UiState.Success)?.data ?: OtaConfig.googleOtaV3Preset()
    val currentItems = (itemsState as? UiState.Success)?.data.orEmpty()

    var appTitle by remember { mutableStateOf(currentConfig.appTitle) }
    var notice by remember { mutableStateOf(currentConfig.notice) }
    var version by remember { mutableLongStateOf(currentConfig.version) }
    var fromGoogle by remember { mutableStateOf(currentConfig.fromGoogle) }
    var otaEnabled by remember { mutableStateOf(currentConfig.otaEnabled) }
    var signature by remember { mutableStateOf(currentConfig.signature) }
    var source by remember { mutableStateOf(currentConfig.source) }
    var provider by remember { mutableStateOf(currentConfig.provider) }
    var syncChannel by remember { mutableStateOf(currentConfig.syncChannel) }
    var themeColor by remember { mutableStateOf(currentConfig.themeColor) }
    var newFeatureEnabled by remember { mutableStateOf(currentConfig.newFeatureEnabled) }
    var newFeatureTitle by remember { mutableStateOf(currentConfig.newFeatureTitle) }
    var newFeatureDesc by remember { mutableStateOf(currentConfig.newFeatureDesc) }

    LaunchedEffect(
        currentConfig.version,
        currentConfig.fromGoogle,
        currentConfig.otaEnabled,
        currentConfig.appTitle,
        currentConfig.notice,
        currentConfig.signature,
        currentConfig.source,
        currentConfig.provider,
        currentConfig.syncChannel,
        currentConfig.themeColor,
        currentConfig.newFeatureEnabled,
        currentConfig.newFeatureTitle,
        currentConfig.newFeatureDesc,
    ) {
        appTitle = currentConfig.appTitle
        notice = currentConfig.notice
        version = currentConfig.version
        fromGoogle = currentConfig.fromGoogle
        otaEnabled = currentConfig.otaEnabled
        signature = currentConfig.signature
        source = currentConfig.source
        provider = currentConfig.provider
        syncChannel = currentConfig.syncChannel
        themeColor = currentConfig.themeColor
        newFeatureEnabled = currentConfig.newFeatureEnabled
        newFeatureTitle = currentConfig.newFeatureTitle
        newFeatureDesc = currentConfig.newFeatureDesc
    }

    var showAddCardDialog by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = blueAccent,
        unfocusedBorderColor = CardBorder,
        focusedLabelColor = blueAccent,
        unfocusedLabelColor = TextMuted,
        focusedTextColor = TextPrimary,
        unfocusedTextColor = TextPrimary,
        cursorColor = blueAccent,
    )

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
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "OTA कंट्रोल कंसोल"
                        } else {
                            "OTA Control Console"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                    )
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "Firebase OTA v4 डेटा और सिग्नेचर मैनेज करें"
                        } else {
                            "Push Neon Chat OTA v4 & signature updates"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.88f),
                    )
                }

                Button(
                    onClick = { showAddCardDialog = true },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = blueAccent,
                    ),
                    modifier = Modifier.testTag("open_add_card_dialog_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (language == OtaLanguage.HINDI) "कार्ड" else "Card",
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Quick 1-tap syncOtaBackendNow action card for v4 Neon Chat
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
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "Google OTA v4 (Neon Chat) सिंक"
                        } else {
                            "Google OTA v4 (Neon Chat) Sync"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = blueAccent,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "एक टैप में Neon Chat v4 (Live Chat, Photo, Voice, Call + White Theme) व वेरीफ़ाइड सिग्नेचर पुश करें।"
                        } else {
                            "Push the verified Neon Chat v4 featureUpdate payload to Firestore in one tap."
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )
                    Button(
                        onClick = onSyncOtaBackendNow,
                        enabled = !isSaving,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blueAccent,
                            contentColor = Color.White,
                        ),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("sync_ota_backend_now_button"),
                    ) {
                        Icon(Icons.Filled.Bolt, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (language == OtaLanguage.HINDI) {
                                "Google OTA v4 अभी सिंक करें"
                            } else {
                                "Sync Google OTA v4 Now"
                            },
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }

            // Remote OTA Payload Editor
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
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "लाइव OTA पेलोड एडिटर"
                        } else {
                            "Live OTA Payload Editor"
                        },
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary,
                    )
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "यहाँ से बदलाव पुश करते ही सभी कनेक्टेड स्क्रीन तुरंत अपडेट होंगी"
                        } else {
                            "Push remote changes to Firestore in real time"
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextSecondary,
                    )

                    OutlinedTextField(
                        value = appTitle,
                        onValueChange = { if (it.length <= 80) appTitle = it },
                        label = { Text(if (language == OtaLanguage.HINDI) "ऐप शीर्षक (appTitle)" else "App Title") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_app_title"),
                    )

                    OutlinedTextField(
                        value = notice,
                        onValueChange = { if (it.length <= 500) notice = it },
                        label = { Text(if (language == OtaLanguage.HINDI) "स्टेटस मैसेज / नोटिस" else "Status Message / Notice") },
                        minLines = 2,
                        maxLines = 4,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_notice"),
                    )

                    // Version stepper
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text(
                                text = if (language == OtaLanguage.HINDI) "OTA वर्ज़न" else "OTA Version",
                                style = MaterialTheme.typography.labelLarge,
                                color = TextSecondary,
                            )
                            Text(
                                text = "v$version",
                                style = MaterialTheme.typography.headlineMedium,
                                color = blueAccent,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(
                                onClick = { if (version > 1L) version -= 1L },
                                border = BorderStroke(1.dp, CardBorder),
                                modifier = Modifier.testTag("version_minus_button"),
                            ) {
                                Text("-1", color = TextPrimary)
                            }
                            Button(
                                onClick = { if (version < 999999L) version += 1L },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = blueAccent,
                                    contentColor = Color.White,
                                ),
                                modifier = Modifier.testTag("version_plus_button"),
                            ) {
                                Text("+1 Bump", fontWeight = FontWeight.Bold)
                            }
                        }
                    }

                    // Header Accent Color Picker
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (language == OtaLanguage.HINDI) {
                                "रिमोट हेडर थीम कलर ($themeColor)"
                            } else {
                                "Remote Header Accent ($themeColor)"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = TextSecondary,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            NeonPresetColors.forEach { (hex, _) ->
                                val swatchColor = parseHexColorOrDefault(hex)
                                val isSelected = themeColor.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .minimumInteractiveComponentSize()
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            width = if (isSelected) 3.dp else 1.dp,
                                            color = if (isSelected) TextPrimary else CardBorder,
                                            shape = CircleShape,
                                        )
                                        .clickable { themeColor = hex }
                                        .testTag("color_swatch_$hex"),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Box(
                                            modifier = Modifier
                                                .size(12.dp)
                                                .clip(CircleShape)
                                                .background(Color.White)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Feature Flag Switch & Fields
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = SurfaceSoft,
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = if (language == OtaLanguage.HINDI) {
                                        "फ़ीचर अपडेट (hasNewFeature)"
                                    } else {
                                        "Feature Update (hasNewFeature)"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = TextPrimary,
                                )
                                Switch(
                                    checked = newFeatureEnabled,
                                    onCheckedChange = { newFeatureEnabled = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = blueAccent,
                                    ),
                                    modifier = Modifier.testTag("switch_new_feature"),
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = "fromGoogle",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                                Switch(
                                    checked = fromGoogle,
                                    onCheckedChange = { fromGoogle = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = NeonMint,
                                    ),
                                    modifier = Modifier.testTag("switch_from_google"),
                                )
                            }
                            OutlinedTextField(
                                value = newFeatureTitle,
                                onValueChange = { if (it.length <= 120) newFeatureTitle = it },
                                label = { Text(if (language == OtaLanguage.HINDI) "फ़ीचर नाम (featureName)" else "Feature Name") },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_feature_title"),
                            )
                            OutlinedTextField(
                                value = newFeatureDesc,
                                onValueChange = { if (it.length <= 500) newFeatureDesc = it },
                                label = { Text(if (language == OtaLanguage.HINDI) "फ़ीचर विवरण (description)" else "Feature Description") },
                                minLines = 2,
                                colors = fieldColors,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("input_feature_desc"),
                            )
                        }
                    }

                    // Signature Verification Controls
                    OutlinedTextField(
                        value = signature,
                        onValueChange = { if (it.length <= 120) signature = it },
                        label = { Text("Google OTA Signature") },
                        singleLine = true,
                        colors = fieldColors,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("input_signature"),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        OutlinedButton(
                            onClick = { onRestoreVerifiedSig(currentConfig) },
                            border = BorderStroke(1.dp, NeonMint.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("restore_verified_sig_button"),
                        ) {
                            Icon(Icons.Filled.VerifiedUser, contentDescription = null, tint = NeonMint, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Verify Sig", color = NeonMint)
                        }
                        OutlinedButton(
                            onClick = { onTestUntrustedSig(currentConfig) },
                            border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("test_untrusted_sig_button"),
                        ) {
                            Icon(Icons.Filled.GppBad, contentDescription = null, tint = ErrorCrimson, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Simulate Mismatch", color = ErrorCrimson)
                        }
                    }

                    Button(
                        onClick = {
                            onSaveConfig(
                                currentConfig.copy(
                                    otaEnabled = otaEnabled,
                                    syncChannel = syncChannel.ifBlank { "firebase-realtime-ota" },
                                    fromGoogle = fromGoogle,
                                    provider = provider.ifBlank { "Google" },
                                    appTitle = appTitle.ifBlank { "Neon Chat" },
                                    notice = notice,
                                    version = version.coerceAtLeast(1L),
                                    signature = signature.ifBlank { EXPECTED_STUDIO_SIGNATURE },
                                    source = source.ifBlank { "Google AI Studio" },
                                    themeColor = if (themeColor.matches(Regex("^#[0-9A-Fa-f]{6}$"))) themeColor else "#1565C0",
                                    newFeatureEnabled = newFeatureEnabled,
                                    newFeatureTitle = newFeatureTitle,
                                    newFeatureDesc = newFeatureDesc,
                                )
                            )
                        },
                        enabled = !isSaving,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = blueAccent,
                            contentColor = Color.White,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                            .testTag("push_ota_update_button"),
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp,
                            )
                        } else {
                            Icon(Icons.Filled.CloudUpload, contentDescription = null)
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (language == OtaLanguage.HINDI) {
                                    "लाइव OTA अपडेट पुश करें"
                                } else {
                                    "Push Live OTA Update"
                                },
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }

            // Live JSON Payload Inspector matching ota_backend structure
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = SurfaceSoft,
                border = BorderStroke(1.dp, CardBorder),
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
                        Icon(Icons.Filled.Code, contentDescription = null, tint = blueAccent, modifier = Modifier.size(18.dp))
                        Text(
                            text = "Live ota_backend JSON Payload",
                            style = MaterialTheme.typography.titleMedium,
                            color = TextPrimary,
                        )
                    }

                    val jsonPreview = remember(currentConfig, currentItems) {
                        buildOtaJsonPreview(currentConfig, currentItems)
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF0F172A),
                        border = BorderStroke(1.dp, CardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = jsonPreview,
                            style = MonoCodeStyle,
                            color = Color(0xFF34D399),
                            modifier = Modifier
                                .padding(12.dp)
                                .testTag("ota_json_preview"),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
        }
    }

    if (showAddCardDialog) {
        AddOtaCardDialog(
            language = language,
            blueAccent = blueAccent,
            onDismiss = { showAddCardDialog = false },
            onConfirm = { title, desc, tag ->
                val nextOrder = (currentItems.maxOfOrNull { it.sortOrder } ?: 0L) + 1L
                onAddItem(title, desc, tag, nextOrder)
                showAddCardDialog = false
            },
        )
    }
}

@Composable
private fun AddOtaCardDialog(
    language: OtaLanguage,
    blueAccent: Color,
    onDismiss: () -> Unit,
    onConfirm: (title: String, desc: String, tag: String) -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var tag by remember { mutableStateOf("UPDATE") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = BgWhite,
        title = {
            Text(
                text = if (language == OtaLanguage.HINDI) "नया OTA कार्ड जोड़ें" else "Add Dynamic OTA Card",
                color = TextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text(if (language == OtaLanguage.HINDI) "शीर्षक" else "Title") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_card_title"),
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { if (it.length <= 500) desc = it },
                    label = { Text(if (language == OtaLanguage.HINDI) "विवरण" else "Description") },
                    minLines = 2,
                    modifier = Modifier.testTag("dialog_card_desc"),
                )
                OutlinedTextField(
                    value = tag,
                    onValueChange = { if (it.length <= 40) tag = it },
                    label = { Text(if (language == OtaLanguage.HINDI) "टैग (जैसे LIVE, CHAT)" else "Tag (e.g., LIVE)") },
                    singleLine = true,
                    modifier = Modifier.testTag("dialog_card_tag"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(title, desc, tag) },
                enabled = title.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = blueAccent, contentColor = Color.White),
                modifier = Modifier.testTag("dialog_confirm_add_card"),
            ) {
                Text(if (language == OtaLanguage.HINDI) "जोड़ें" else "Add", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(if (language == OtaLanguage.HINDI) "रद्द करें" else "Cancel", color = TextSecondary)
            }
        },
    )
}

private fun buildOtaJsonPreview(config: OtaConfig, items: List<OtaItem>): String {
    val root = JSONObject()
    val ota = JSONObject().apply {
        put("otaEnabled", config.otaEnabled)
        put("syncChannel", config.syncChannel)
        put("fromGoogle", config.fromGoogle)
        put("provider", config.provider)
        put("studio", config.source)
        put("signature", config.signature)
        put("version", config.version)
        put("themeColor", config.themeColor)
        put(
            "featureUpdate",
            JSONObject().apply {
                put("hasNewFeature", config.newFeatureEnabled)
                put("featureName", config.newFeatureTitle)
                put("statusMessage", config.notice)
                put("description", config.newFeatureDesc)
            }
        )
        val itemsJson = JSONObject()
        items.forEachIndexed { idx, item ->
            itemsJson.put(
                "item${idx + 1}",
                JSONObject().apply {
                    put("title", item.title)
                    put("desc", item.desc)
                    put("enabled", item.enabled)
                }
            )
        }
        put("items", itemsJson)
    }
    root.put("ota_backend", ota)
    return root.toString(2)
}
