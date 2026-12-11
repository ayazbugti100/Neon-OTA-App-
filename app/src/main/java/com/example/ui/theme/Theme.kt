package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.shape.RoundedCornerShape

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun NeonOtaTheme(
    neonAccent: Color = NeonCyan,
    content: @Composable () -> Unit,
) {
    val animatedPrimary by animateColorAsState(
        targetValue = neonAccent,
        animationSpec = tween(durationMillis = 450),
        label = "neonAccentColor"
    )

    val colorScheme = darkColorScheme(
        primary = animatedPrimary,
        onPrimary = ObsidianBg,
        primaryContainer = animatedPrimary.copy(alpha = 0.16f),
        onPrimaryContainer = animatedPrimary,
        secondary = NeonMagenta,
        onSecondary = TextPrimary,
        secondaryContainer = NeonMagenta.copy(alpha = 0.18f),
        onSecondaryContainer = TextPrimary,
        tertiary = NeonMint,
        onTertiary = ObsidianBg,
        tertiaryContainer = NeonMint.copy(alpha = 0.14f),
        onTertiaryContainer = NeonMint,
        background = ObsidianBg,
        onBackground = TextPrimary,
        surface = SurfaceDark,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceElevated,
        onSurfaceVariant = TextSecondary,
        outline = GlassBorder,
        outlineVariant = animatedPrimary.copy(alpha = 0.35f),
        error = ErrorCrimson,
        onError = TextPrimary,
        errorContainer = ErrorCrimson.copy(alpha = 0.16f),
        onErrorContainer = ErrorCrimson,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
