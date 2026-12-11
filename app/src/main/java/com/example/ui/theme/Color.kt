package com.example.ui.theme

import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF090B10)
val SurfaceDark = Color(0xFF10141D)
val SurfaceElevated = Color(0xFF161C28)
val SurfaceGlass = Color(0x12FFFFFF)
val GlassBorder = Color(0x24FFFFFF)

val NeonCyan = Color(0xFF00F3FF)
val NeonMagenta = Color(0xFFBC13FE)
val NeonMint = Color(0xFF00FF88)
val NeonPink = Color(0xFFFF2E93)
val AmberWarn = Color(0xFFFFAA00)
val ErrorCrimson = Color(0xFFFF5555)
val SkyBlue = Color(0xFF38BDF8)

val TextPrimary = Color(0xFFFFFFFF)
val TextSecondary = Color(0xFFCBD5E1)
val TextMuted = Color(0xFF64748B)

val NeonPresetColors = listOf(
    "#00F3FF" to "Electric Cyan",
    "#00FF88" to "Cyber Mint",
    "#BC13FE" to "Hyper Violet",
    "#FF2E93" to "Laser Pink",
    "#FFAA00" to "Solar Amber",
    "#38BDF8" to "Holo Blue",
)

fun parseHexColorOrDefault(hex: String, fallback: Color = NeonCyan): Color {
    val clean = hex.trim()
    if (!clean.matches(Regex("^#[0-9A-Fa-f]{6}$"))) return fallback
    return try {
        val colorInt = android.graphics.Color.parseColor(clean)
        Color(colorInt)
    } catch (_: IllegalArgumentException) {
        fallback
    }
}
