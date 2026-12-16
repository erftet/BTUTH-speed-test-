package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.model.AccentPalette

data class LiquidGlassPalette(
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val downloadGlow: Color,
    val uploadGlow: Color,
    val darkBgTop: Color,
    val darkBgMid: Color,
    val darkBgBottom: Color,
    val lightBgTop: Color,
    val lightBgMid: Color,
    val lightBgBottom: Color
)

fun paletteFor(accent: AccentPalette): LiquidGlassPalette = when (accent) {
    AccentPalette.AQUA_SAPPHIRE -> LiquidGlassPalette(
        primary = Color(0xFF00E5FF),
        secondary = Color(0xFF6366F1),
        tertiary = Color(0xFF10F5CC),
        downloadGlow = Color(0xFF00F0FF),
        uploadGlow = Color(0xFFA78BFA),
        darkBgTop = Color(0xFF030816),
        darkBgMid = Color(0xFF07132B),
        darkBgBottom = Color(0xFF02050E),
        lightBgTop = Color(0xFFE6F4FF),
        lightBgMid = Color(0xFFF3F7FF),
        lightBgBottom = Color(0xFFDFEBF9)
    )
    AccentPalette.PRISM_CYAN -> LiquidGlassPalette(
        primary = Color(0xFF22D3EE),
        secondary = Color(0xFF3B82F6),
        tertiary = Color(0xFF34D399),
        downloadGlow = Color(0xFF38BDF8),
        uploadGlow = Color(0xFFC084FC),
        darkBgTop = Color(0xFF031018),
        darkBgMid = Color(0xFF061E2C),
        darkBgBottom = Color(0xFF02090E),
        lightBgTop = Color(0xFFE0FAFF),
        lightBgMid = Color(0xFFF0FBFE),
        lightBgBottom = Color(0xFFD9F1F9)
    )
    AccentPalette.EMERALD_PULSE -> LiquidGlassPalette(
        primary = Color(0xFF10F5A8),
        secondary = Color(0xFF06B6D4),
        tertiary = Color(0xFFA3E635),
        downloadGlow = Color(0xFF34D399),
        uploadGlow = Color(0xFF38BDF8),
        darkBgTop = Color(0xFF02110E),
        darkBgMid = Color(0xFF05221C),
        darkBgBottom = Color(0xFF020A08),
        lightBgTop = Color(0xFFE2FDF3),
        lightBgMid = Color(0xFFF0FCF8),
        lightBgBottom = Color(0xFFD9F4EA)
    )
    AccentPalette.SUNSET_CORAL -> LiquidGlassPalette(
        primary = Color(0xFFFB7185),
        secondary = Color(0xFFF59E0B),
        tertiary = Color(0xFFA855F7),
        downloadGlow = Color(0xFFFB923C),
        uploadGlow = Color(0xFFF472B6),
        darkBgTop = Color(0xFF13060F),
        darkBgMid = Color(0xFF220C1A),
        darkBgBottom = Color(0xFF0A0308),
        lightBgTop = Color(0xFFFFEDE9),
        lightBgMid = Color(0xFFFFF5F2),
        lightBgBottom = Color(0xFFFCE3EA)
    )
    AccentPalette.VIOLET_FROST -> LiquidGlassPalette(
        primary = Color(0xFFC084FC),
        secondary = Color(0xFF38BDF8),
        tertiary = Color(0xFFF472B6),
        downloadGlow = Color(0xFFC084FC),
        uploadGlow = Color(0xFF38BDF8),
        darkBgTop = Color(0xFF090518),
        darkBgMid = Color(0xFF140D2F),
        darkBgBottom = Color(0xFF05030D),
        lightBgTop = Color(0xFFF1ECFF),
        lightBgMid = Color(0xFFF8F5FF),
        lightBgBottom = Color(0xFFE9E2FE)
    )
}

val StatusGreen = Color(0xFF22C55E)
val StatusAmber = Color(0xFFF59E0B)
val StatusRed = Color(0xFFEF4444)
val StatusCyan = Color(0xFF06B6D4)
