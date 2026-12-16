package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalLiquidGlass
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Multi-layered iOS 27 inspired Liquid Glass animated aurora background.
 */
@Composable
fun LiquidBackground(
    tiltOffset: Offset = Offset.Zero,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val extras = LocalLiquidGlass.current
    val palette = extras.palette
    val isDark = extras.isDark

    val infinite = rememberInfiniteTransition(label = "liquid_bg")
    val phase by if (extras.animationsEnabled) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = (2f * PI).toFloat(),
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 15000, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "aurora_phase"
        )
    } else {
        remember { mutableFloatStateOf(0.8f) }
    }

    val topColor by animateColorAsState(
        targetValue = if (isDark) palette.darkBgTop else palette.lightBgTop,
        animationSpec = tween(500),
        label = "bg_top"
    )
    val midColor by animateColorAsState(
        targetValue = if (isDark) palette.darkBgMid else palette.lightBgMid,
        animationSpec = tween(500),
        label = "bg_mid"
    )
    val bottomColor by animateColorAsState(
        targetValue = if (isDark) palette.darkBgBottom else palette.lightBgBottom,
        animationSpec = tween(500),
        label = "bg_bottom"
    )

    val bgBrush = Brush.verticalGradient(colors = listOf(topColor, midColor, bottomColor))

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bgBrush)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val tiltShiftX = tiltOffset.x * w * 0.08f
            val tiltShiftY = tiltOffset.y * h * 0.05f

            val blob1Center = Offset(
                x = w * (0.20f + 0.09f * cos(phase)) + tiltShiftX,
                y = h * (0.16f + 0.06f * sin(phase)) + tiltShiftY
            )
            val blob2Center = Offset(
                x = w * (0.82f + 0.09f * sin(phase * 0.8f)) - tiltShiftX * 0.8f,
                y = h * (0.46f + 0.08f * cos(phase * 0.9f)) - tiltShiftY * 0.7f
            )
            val blob3Center = Offset(
                x = w * (0.34f + 0.11f * sin(phase * 1.1f)) + tiltShiftX * 0.5f,
                y = h * (0.86f + 0.05f * cos(phase * 0.7f))
            )

            val alphaScale = if (isDark) 0.30f else 0.24f
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.primary.copy(alpha = alphaScale), Color.Transparent),
                    center = blob1Center,
                    radius = w * 0.80f
                ),
                center = blob1Center,
                radius = w * 0.80f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.secondary.copy(alpha = alphaScale * 0.92f), Color.Transparent),
                    center = blob2Center,
                    radius = w * 0.74f
                ),
                center = blob2Center,
                radius = w * 0.74f
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.tertiary.copy(alpha = alphaScale * 0.78f), Color.Transparent),
                    center = blob3Center,
                    radius = w * 0.68f
                ),
                center = blob3Center,
                radius = w * 0.68f
            )
        }
        content()
    }
}

/**
 * Translucent iOS 27 Liquid Glass card with crisp LocalContentColor, specular edge refraction,
 * press-down spring compression, and tilt-reactive highlights.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(26.dp),
    cornerRadius: Dp = 26.dp,
    tiltOffset: Offset = Offset.Zero,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    accentTint: Color? = null,
    onClick: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val extras = LocalLiquidGlass.current
    val isDark = extras.isDark
    val glassOn = extras.glassEffectsEnabled
    val haptic = LocalHapticFeedback.current

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        if (isPressed && onClick != null) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (onClick != null && isPressed && extras.animationsEnabled) 0.965f else 1f,
        animationSpec = spring(stiffness = 580f, dampingRatio = 0.68f),
        label = "card_press_scale"
    )

    val pressGlowAlpha by animateFloatAsState(
        targetValue = if (onClick != null && isPressed) 0.18f else 0f,
        animationSpec = tween(140),
        label = "card_press_glow"
    )

    val baseSurface = if (isDark) {
        if (glassOn) Color(0xFF0E1D38).copy(alpha = 0.60f) else Color(0xFF0C182E).copy(alpha = 0.95f)
    } else {
        if (glassOn) Color.White.copy(alpha = 0.68f) else Color.White.copy(alpha = 0.97f)
    }

    val specularBrush = remember(isDark, glassOn, tiltOffset, accentTint, pressGlowAlpha) {
        val highlightStart = if (isDark) Color.White.copy(alpha = 0.22f + pressGlowAlpha)
        else Color.White.copy(alpha = 0.92f)
        val highlightEnd = (accentTint ?: extras.palette.primary).copy(
            alpha = (if (isDark) 0.11f else 0.14f) + pressGlowAlpha
        )

        val dx = tiltOffset.x * 170f
        val dy = tiltOffset.y * 130f
        Brush.linearGradient(
            colors = if (glassOn) {
                listOf(highlightStart, Color.Transparent, highlightEnd)
            } else {
                listOf(baseSurface, baseSurface)
            },
            start = Offset(0f + dx, 0f + dy),
            end = Offset(780f + dx, 580f + dy)
        )
    }

    val borderBrush = remember(isDark, glassOn, tiltOffset, accentTint, isPressed) {
        val topHighlight = if (isDark) Color.White.copy(alpha = if (isPressed) 0.65f else 0.38f)
        else Color.White.copy(alpha = 0.98f)
        val midRefract = (accentTint ?: extras.palette.primary).copy(alpha = if (isPressed) 0.55f else 0.28f)
        val bottomEdge = if (isDark) Color.White.copy(alpha = 0.08f) else Color(0xFF64748B).copy(alpha = 0.18f)
        Brush.linearGradient(
            colors = listOf(topHighlight, midRefract, bottomEdge),
            start = Offset(tiltOffset.x * 90f, 0f),
            end = Offset(620f, 620f + tiltOffset.y * 90f)
        )
    }

    val clickableMod = if (onClick != null) {
        Modifier
            .minimumInteractiveComponentSize()
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = extras.palette.primary),
                onClick = onClick
            )
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (isDark) 16.dp else 10.dp,
                shape = shape,
                ambientColor = (accentTint ?: extras.palette.primary).copy(alpha = 0.22f),
                spotColor = Color.Black.copy(alpha = if (isDark) 0.50f else 0.16f)
            )
            .clip(shape)
            .background(baseSurface)
            .background(specularBrush)
            .border(width = 1.15.dp, brush = borderBrush, shape = shape)
            .then(clickableMod)
            .padding(contentPadding)
    ) {
        CompositionLocalProvider(
            LocalContentColor provides MaterialTheme.colorScheme.onSurface
        ) {
            content()
        }
    }
}

/**
 * Tactile iOS 27 Liquid Glass button with spring squash-and-stretch, haptic feedback,
 * and luminous refraction border.
 */
@Composable
fun LiquidGlassButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    accentColor: Color = MaterialTheme.colorScheme.primary,
    filled: Boolean = false,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
    content: @Composable BoxScope.() -> Unit
) {
    val extras = LocalLiquidGlass.current
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    LaunchedEffect(isPressed) {
        if (isPressed && enabled) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    val scale by animateFloatAsState(
        targetValue = if (isPressed && enabled && extras.animationsEnabled) 0.92f else 1f,
        animationSpec = spring(stiffness = 650f, dampingRatio = 0.62f),
        label = "glass_btn_scale"
    )

    val bgBrush = if (filled) {
        Brush.linearGradient(
            colors = listOf(
                accentColor.copy(alpha = if (enabled) 0.96f else 0.35f),
                extras.palette.secondary.copy(alpha = if (enabled) 0.90f else 0.30f)
            )
        )
    } else {
        val tint = if (extras.isDark) Color.White.copy(alpha = 0.14f) else Color.White.copy(alpha = 0.78f)
        Brush.linearGradient(
            colors = listOf(
                tint,
                accentColor.copy(alpha = if (extras.isDark) 0.18f else 0.12f)
            )
        )
    }

    val borderBrush = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (isPressed) 0.85f else if (filled) 0.50f else 0.36f),
            accentColor.copy(alpha = if (enabled) 0.55f else 0.20f)
        )
    )

    val resolvedContentColor = if (filled) Color.White else MaterialTheme.colorScheme.onSurface

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                alpha = if (enabled) 1f else 0.55f
            }
            .minimumInteractiveComponentSize()
            .clip(shape)
            .background(bgBrush)
            .border(1.1.dp, borderBrush, shape)
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White),
                onClick = onClick
            )
            .padding(contentPadding),
        contentAlignment = Alignment.Center
    ) {
        CompositionLocalProvider(LocalContentColor provides resolvedContentColor) {
            content()
        }
    }
}
