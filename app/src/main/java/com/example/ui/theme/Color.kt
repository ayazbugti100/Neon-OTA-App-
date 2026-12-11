package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Clean White Theme + Blue Header Palette
val BgWhite = Color(0xFFFFFFFF)
val SurfaceSoft = Color(0xFFF4F7FB)
val SurfaceElevatedLight = Color(0xFFFFFFFF)
val SurfaceBlueTint = Color(0xFFEAF2FF)
val CardBorder = Color(0xFFE2E8F0)

val HeaderBlue = Color(0xFF1565C0)
val HeaderBlueDeep = Color(0xFF0D47A1)
val AccentBlue = Color(0xFF1E88E5)
val NeonSky = Color(0xFF00B0FF)
val NeonCyan = Color(0xFF00B8D4)
val NeonMagenta = Color(0xFF7C3AED)
val NeonMint = Color(0xFF16A34A)
val AmberWarn = Color(0xFFD97706)
val ErrorCrimson = Color(0xFFDC2626)

val TextPrimary = Color(0xFF0F172A)
val TextSecondary = Color(0xFF475569)
val TextMuted = Color(0xFF64748B)

// Keep compatibility aliases for existing OTA tabs on light theme
val ObsidianBg = BgWhite
val SurfaceDark = SurfaceSoft
val SurfaceElevated = SurfaceElevatedLight
val GlassBorder = CardBorder

val NeonPresetColors = listOf(
    "#1565C0" to "Royal Blue",
    "#0284C7" to "Neon Sky",
    "#00897B" to "Teal Mint",
    "#6D28D9" to "Electric Violet",
    "#DB2777" to "Magenta",
    "#D97706" to "Amber Gold",
)

fun parseHexColorOrDefault(hex: String, fallback: Color = HeaderBlue): Color {
    val clean = hex.trim()
    if (!clean.matches(Regex("^#[0-9A-Fa-f]{6}$"))) return fallback
    return try {
        val colorInt = android.graphics.Color.parseColor(clean)
        Color(colorInt)
    } catch (_: IllegalArgumentException) {
        fallback
    }
}
