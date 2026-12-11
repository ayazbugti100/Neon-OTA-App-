package com.example.ui.ota

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GppBad
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.OtaConfig
import com.example.data.model.OtaItem
import com.example.data.model.OtaLanguage
import com.example.data.model.UiState
import com.example.ui.theme.AmberWarn
import com.example.ui.theme.ErrorCrimson
import com.example.ui.theme.GlassBorder
import com.example.ui.theme.MonoCodeStyle
import com.example.ui.theme.NeonMagenta
import com.example.ui.theme.NeonMint
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceDark
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextSecondary

@Composable
fun OtaHomeTab(
    configState: UiState<OtaConfig?>,
    itemsState: UiState<List<OtaItem>>,
    language: OtaLanguage,
    onRetrySeed: () -> Unit,
    onNavigateToConsole: () -> Unit,
    onToggleItem: (OtaItem) -> Unit,
    onDeleteItem: (String) -> Unit,
) {
    val neonColor = MaterialTheme.colorScheme.primary
    val infiniteTransition = rememberInfiniteTransition(label = "otaPulse")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.28f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 850),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "otaDotAlpha",
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("ota_home_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        when (configState) {
            is UiState.Loading -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = SurfaceDark,
                        border = BorderStroke(1.dp, GlassBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(20.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            CircularProgressIndicator(
                                color = neonColor,
                                modifier = Modifier.size(24.dp),
                                strokeWidth = 2.5.dp,
                            )
                            Text(
                                text = if (language == OtaLanguage.HINDI) {
                                    "Firebase से लाइव OTA कॉन्फ़िग कनेक्ट हो रहा है..."
                                } else {
                                    "Connecting to live Firebase OTA config..."
                                },
                                style = MaterialTheme.typography.bodyLarge,
                                color = TextSecondary,
                            )
                        }
                    }
                }
            }

            is UiState.Error -> {
                item {
                    OtaErrorCard(
                        message = configState.message,
                        language = language,
                        onRetry = onRetrySeed,
                    )
                }
            }

            is UiState.Success -> {
                val config = configState.data
                if (config == null) {
                    item {
                        OtaEmptyConfigCard(
                            language = language,
                            onInitialize = onRetrySeed,
                        )
                    }
                } else {
                    val isValidSig = config.isSignatureValid
                    val statusColor = when {
                        !isValidSig -> ErrorCrimson
                        config.isUpdatedOverBase -> NeonMint
                        else -> AmberWarn
                    }
                    val statusText = when {
                        !isValidSig -> "Signature Mismatch"
                        config.isUpdatedOverBase -> "Google OTA v${config.version} Synced"
                        else -> "OTA Paused (v${config.version})"
                    }

                    // Sticky-feel Top OTA App Header Card
                    item {
                        OtaTopHeaderBar(
                            appTitle = config.appTitle,
                            statusText = statusText,
                            statusColor = statusColor,
                            dotAlpha = dotAlpha,
                            neonColor = neonColor,
                        )
                    }

                    // Live OTA Notice Banner with subtle hero artwork
                    item {
                        OtaNoticeBanner(
                            notice = if (!isValidSig) {
                                if (language == OtaLanguage.HINDI) {
                                    "चेतावनी: Google OTA सिग्नेचर वेरीफ़ाई नहीं हुआ।"
                                } else {
                                    "Warning: Google OTA signature could not be verified."
                                }
                            } else {
                                config.notice
                            },
                            version = config.version,
                            syncChannel = config.syncChannel,
                            neonColor = if (isValidSig) neonColor else ErrorCrimson,
                            onEditClick = onNavigateToConsole,
                        )
                    }

                    // Verified Feature Box (mirrors #newFeatureBox from HTML)
                    item {
                        AnimatedVisibility(
                            visible = !isValidSig || config.newFeatureEnabled,
                            enter = fadeIn() + slideInVertically { it / 4 },
                        ) {
                            OtaFeatureVerificationCard(
                                config = config,
                                language = language,
                                onOpenConsole = onNavigateToConsole,
                            )
                        }
                    }
                }
            }
        }

        // Dynamic OTA Items Section Header
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Layers,
                        contentDescription = null,
                        tint = neonColor,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "डायनामिक OTA कार्ड्स"
                        } else {
                            "Dynamic OTA Cards"
                        },
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                    )
                }
                Text(
                    text = if (language == OtaLanguage.HINDI) "लाइव सिंक" else "REALTIME",
                    style = MaterialTheme.typography.labelSmall,
                    color = neonColor,
                )
            }
        }

        when (itemsState) {
            is UiState.Loading -> {
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = neonColor, modifier = Modifier.size(28.dp))
                    }
                }
            }

            is UiState.Error -> {
                item {
                    OtaErrorCard(
                        message = itemsState.message,
                        language = language,
                        onRetry = onRetrySeed,
                    )
                }
            }

            is UiState.Success -> {
                val items = itemsState.data
                if (items.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = SurfaceDark,
                            border = BorderStroke(1.dp, GlassBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(22.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Text(
                                    text = if (language == OtaLanguage.HINDI) {
                                        "अभी कोई OTA कार्ड नहीं है"
                                    } else {
                                        "No OTA cards yet"
                                    },
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White,
                                )
                                Text(
                                    text = if (language == OtaLanguage.HINDI) {
                                        "OTA डेटा टैब से नया डायनामिक कार्ड जोड़ें।"
                                    } else {
                                        "Add a dynamic card from the OTA Data tab."
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = TextSecondary,
                                )
                            }
                        }
                    }
                } else {
                    items(items, key = { it.id }) { item ->
                        OtaGlassItemCard(
                            item = item,
                            neonColor = neonColor,
                            onToggle = { onToggleItem(item) },
                            onDelete = { onDeleteItem(item.id) },
                        )
                    }
                }
            }
        }

        item { Spacer(modifier = Modifier.height(12.dp)) }
    }
}

@Composable
private fun OtaTopHeaderBar(
    appTitle: String,
    statusText: String,
    statusColor: Color,
    dotAlpha: Float,
    neonColor: Color,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = buildAnnotatedString {
                    withStyle(
                        SpanStyle(
                            brush = Brush.horizontalGradient(
                                listOf(Color.White, neonColor)
                            ),
                            fontWeight = FontWeight.Bold,
                        )
                    ) {
                        append(appTitle)
                    }
                },
                style = MaterialTheme.typography.titleLarge,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(end = 10.dp)
                    .testTag("ota_app_title"),
            )

            Surface(
                shape = RoundedCornerShape(50),
                color = statusColor.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, statusColor.copy(alpha = 0.4f)),
                modifier = Modifier.testTag("ota_status_badge"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(statusColor)
                    )
                    Text(
                        text = statusText,
                        style = MaterialTheme.typography.labelSmall,
                        color = statusColor,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun OtaNoticeBanner(
    notice: String,
    version: Long,
    syncChannel: String,
    neonColor: Color,
    onEditClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = SurfaceElevated,
        border = BorderStroke(1.dp, neonColor.copy(alpha = 0.8f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ota_notice_banner"),
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_ota_hero_banner_1796986052554),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.25f,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                neonColor.copy(alpha = 0.16f),
                                NeonMagenta.copy(alpha = 0.14f),
                                ObsidianBg.copy(alpha = 0.65f),
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Bolt,
                            contentDescription = null,
                            tint = neonColor,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = "${syncChannel.uppercase()} • V$version",
                            style = MaterialTheme.typography.labelSmall,
                            color = neonColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    IconButton(
                        onClick = onEditClick,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("edit_ota_banner_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = stringResource(R.string.cd_edit_ota),
                            tint = neonColor,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = notice,
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun OtaFeatureVerificationCard(
    config: OtaConfig,
    language: OtaLanguage,
    onOpenConsole: () -> Unit,
) {
    val isValid = config.isSignatureValid
    val accent = if (isValid) NeonMint else ErrorCrimson

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = accent.copy(alpha = 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ota_feature_verification_card"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = if (isValid) Icons.Filled.Verified else Icons.Filled.GppBad,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (isValid) {
                        "${config.provider} (${config.source}) | Sig: ${config.signature}"
                    } else {
                        if (language == OtaLanguage.HINDI) {
                            "⚠️ चेतावनी: Google OTA सिग्नेचर वेरीफ़ाई नहीं हुआ"
                        } else {
                            "⚠️ Warning: Google OTA signature not verified"
                        }
                    },
                    style = MonoCodeStyle,
                    color = accent,
                )
            }

            if (isValid && config.newFeatureEnabled) {
                Text(
                    text = config.newFeatureTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                )
                Text(
                    text = config.newFeatureDesc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
            } else if (!isValid) {
                Text(
                    text = if (language == OtaLanguage.HINDI) {
                        "सिग्नेचर अमान्य होने के कारण नया फ़ीचर मॉड्यूल सुरक्षित रूप से लॉक कर दिया गया है।"
                    } else {
                        "Feature module locked because the incoming OTA signature failed verification."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = TextSecondary,
                )
                Button(
                    onClick = onOpenConsole,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ErrorCrimson,
                        contentColor = Color.White,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("inspect_untrusted_sig_button"),
                ) {
                    Text(
                        text = if (language == OtaLanguage.HINDI) {
                            "OTA कंसोल में सिग्नेचर ठीक करें"
                        } else {
                            "Fix Signature in OTA Console"
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun OtaGlassItemCard(
    item: OtaItem,
    neonColor: Color,
    onToggle: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = SurfaceDark.copy(alpha = if (item.enabled) 0.92f else 0.55f),
        border = BorderStroke(
            width = 1.dp,
            color = if (item.enabled) neonColor.copy(alpha = 0.28f) else GlassBorder,
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ota_item_card_${item.id}"),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = neonColor.copy(alpha = 0.14f),
                ) {
                    Text(
                        text = item.tag.ifBlank { "OTA" },
                        style = MaterialTheme.typography.labelSmall,
                        color = neonColor,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = item.enabled,
                        onCheckedChange = { onToggle() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = ObsidianBg,
                            checkedTrackColor = neonColor,
                        ),
                        modifier = Modifier.testTag("toggle_item_${item.id}"),
                    )
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_item_${item.id}"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = stringResource(R.string.cd_delete_item),
                            tint = TextMuted,
                        )
                    }
                }
            }

            Text(
                text = item.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (item.enabled) Color.White else TextMuted,
            )
            if (item.desc.isNotBlank()) {
                Text(
                    text = item.desc,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (item.enabled) TextSecondary else TextMuted,
                )
            }
        }
    }
}

@Composable
private fun OtaEmptyConfigCard(
    language: OtaLanguage,
    onInitialize: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = SurfaceDark,
        border = BorderStroke(1.dp, GlassBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = if (language == OtaLanguage.HINDI) {
                    "OTA कॉन्फ़िग प्रारंभ करें"
                } else {
                    "Initialize OTA Config"
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
            )
            Button(
                onClick = onInitialize,
                modifier = Modifier.testTag("init_ota_button"),
            ) {
                Text(
                    text = if (language == OtaLanguage.HINDI) {
                        "डिफ़ॉल्ट v2 OTA लोड करें"
                    } else {
                        "Load Default v2 OTA"
                    }
                )
            }
        }
    }
}

@Composable
private fun OtaErrorCard(
    message: String,
    language: OtaLanguage,
    onRetry: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = ErrorCrimson.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, ErrorCrimson.copy(alpha = 0.45f)),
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
                Icon(
                    imageVector = Icons.Filled.CloudOff,
                    contentDescription = null,
                    tint = ErrorCrimson,
                )
                Text(
                    text = if (language == OtaLanguage.HINDI) "सिंक त्रुटि" else "Sync Error",
                    style = MaterialTheme.typography.titleMedium,
                    color = ErrorCrimson,
                )
            }
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = TextSecondary,
            )
            Button(
                onClick = onRetry,
                colors = ButtonDefaults.buttonColors(containerColor = ErrorCrimson),
                modifier = Modifier.testTag("retry_sync_button"),
            ) {
                Text(if (language == OtaLanguage.HINDI) "पुनः प्रयास करें" else "Retry")
            }
        }
    }
}
