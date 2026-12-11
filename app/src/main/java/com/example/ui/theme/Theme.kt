package com.example.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

val AppShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
)

@Composable
fun NeonOtaTheme(
    neonAccent: Color = HeaderBlue,
    content: @Composable () -> Unit,
) {
    val animatedPrimary by animateColorAsState(
        targetValue = neonAccent,
        animationSpec = tween(durationMillis = 400),
        label = "headerAccentColor",
    )

    val colorScheme = lightColorScheme(
        primary = animatedPrimary,
        onPrimary = Color.White,
        primaryContainer = animatedPrimary.copy(alpha = 0.12f),
        onPrimaryContainer = animatedPrimary,
        secondary = NeonSky,
        onSecondary = Color.White,
        secondaryContainer = SurfaceBlueTint,
        onSecondaryContainer = HeaderBlueDeep,
        tertiary = NeonMint,
        onTertiary = Color.White,
        tertiaryContainer = NeonMint.copy(alpha = 0.12f),
        onTertiaryContainer = NeonMint,
        background = BgWhite,
        onBackground = TextPrimary,
        surface = BgWhite,
        onSurface = TextPrimary,
        surfaceVariant = SurfaceSoft,
        onSurfaceVariant = TextSecondary,
        outline = CardBorder,
        outlineVariant = animatedPrimary.copy(alpha = 0.35f),
        error = ErrorCrimson,
        onError = Color.White,
        errorContainer = ErrorCrimson.copy(alpha = 0.12f),
        onErrorContainer = ErrorCrimson,
    )

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AppTypography,
        shapes = AppShapes,
        content = content,
    )
}
