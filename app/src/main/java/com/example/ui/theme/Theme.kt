package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import com.example.i18n.LocalStrings
import com.example.i18n.stringsFor
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.ThemeMode

data class LiquidGlassThemeExtras(
    val isDark: Boolean,
    val palette: LiquidGlassPalette,
    val glassEffectsEnabled: Boolean,
    val animationsEnabled: Boolean,
    val tiltReflectionEnabled: Boolean
)

val LocalLiquidGlass = compositionLocalOf {
    LiquidGlassThemeExtras(
        isDark = true,
        palette = paletteFor(AccentPalette.AQUA_SAPPHIRE),
        glassEffectsEnabled = true,
        animationsEnabled = true,
        tiltReflectionEnabled = true
    )
}

@Composable
fun SpeedTestLiquidGlassTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accentPalette: AccentPalette = AccentPalette.AQUA_SAPPHIRE,
    language: AppLanguage = AppLanguage.ENGLISH,
    glassEffectsEnabled: Boolean = true,
    animationsEnabled: Boolean = true,
    tiltReflectionEnabled: Boolean = true,
    content: @Composable () -> Unit
) {
    val isDark = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }
    val palette = paletteFor(accentPalette)

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = Color(0xFF04101D),
            primaryContainer = palette.primary.copy(alpha = 0.22f),
            onPrimaryContainer = Color(0xFFEAF6FF),
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondary.copy(alpha = 0.22f),
            onSecondaryContainer = Color(0xFFEDF0FF),
            tertiary = palette.tertiary,
            onTertiary = Color(0xFF031512),
            background = palette.darkBgBottom,
            onBackground = Color(0xFFF3F8FF),
            surface = Color(0xFF0E1B33),
            onSurface = Color(0xFFF3F8FF),
            surfaceVariant = Color(0xFF162848),
            onSurfaceVariant = Color(0xFFAEC2DF),
            outline = Color.White.copy(alpha = 0.22f),
            outlineVariant = Color.White.copy(alpha = 0.10f),
            error = StatusRed,
            onError = Color.White
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = Color.White,
            primaryContainer = palette.primary.copy(alpha = 0.16f),
            onPrimaryContainer = Color(0xFF08243E),
            secondary = palette.secondary,
            onSecondary = Color.White,
            secondaryContainer = palette.secondary.copy(alpha = 0.15f),
            onSecondaryContainer = Color(0xFF1E1B4B),
            tertiary = palette.tertiary,
            onTertiary = Color.White,
            background = palette.lightBgMid,
            onBackground = Color(0xFF0C1A2E),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF0C1A2E),
            surfaceVariant = Color(0xFFE7EFFA),
            onSurfaceVariant = Color(0xFF475B77),
            outline = Color(0xFF0C1A2E).copy(alpha = 0.14f),
            outlineVariant = Color(0xFF0C1A2E).copy(alpha = 0.08f),
            error = StatusRed,
            onError = Color.White
        )
    }

    val layoutDirection = if (language == AppLanguage.ARABIC) LayoutDirection.Rtl else LayoutDirection.Ltr
    val strings = stringsFor(language)
    val extras = LiquidGlassThemeExtras(
        isDark = isDark,
        palette = palette,
        glassEffectsEnabled = glassEffectsEnabled,
        animationsEnabled = animationsEnabled,
        tiltReflectionEnabled = tiltReflectionEnabled
    )

    CompositionLocalProvider(
        LocalLayoutDirection provides layoutDirection,
        LocalStrings provides strings,
        LocalLiquidGlass provides extras
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typographyFor(language),
            content = content
        )
    }
}
