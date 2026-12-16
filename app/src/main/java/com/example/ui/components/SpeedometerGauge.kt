package com.example.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.GaugeStyle
import com.example.model.SpeedSample
import com.example.model.SpeedUnit
import com.example.model.TestPhase
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.ln
import kotlin.math.sin

@Composable
fun SpeedometerGauge(
    speedMbps: Double,
    phase: TestPhase,
    gaugeStyle: GaugeStyle,
    speedUnit: SpeedUnit,
    samples: List<SpeedSample>,
    modifier: Modifier = Modifier
) {
    val extras = LocalLiquidGlass.current
    val palette = extras.palette
    val isDark = extras.isDark

    val isTesting = phase == TestPhase.DOWNLOAD || phase == TestPhase.UPLOAD ||
        phase == TestPhase.PING_JITTER || phase == TestPhase.DNS_CHECK ||
        phase == TestPhase.VERIFYING_SERVER

    val normalizedTarget = remember(speedMbps) {
        if (speedMbps <= 0.0) 0f
        else (ln(1.0 + speedMbps) / ln(1.0 + 1000.0)).toFloat().coerceIn(0f, 1f)
    }

    val animatedFraction by animateFloatAsState(
        targetValue = normalizedTarget,
        animationSpec = if (extras.animationsEnabled) {
            spring(dampingRatio = 0.74f, stiffness = 135f)
        } else {
            tween(0)
        },
        label = "gauge_needle"
    )

    val animatedSpeedDisplay by animateFloatAsState(
        targetValue = speedMbps.toFloat(),
        animationSpec = if (extras.animationsEnabled) {
            tween(durationMillis = 150, easing = FastOutSlowInEasing)
        } else {
            tween(0)
        },
        label = "speed_number"
    )

    val infinite = rememberInfiniteTransition(label = "gauge_waves")
    val wavePulse by if (extras.animationsEnabled && isTesting) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1700, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "wave_pulse"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val targetColor = when (phase) {
        TestPhase.UPLOAD -> palette.uploadGlow
        TestPhase.DOWNLOAD -> palette.downloadGlow
        TestPhase.COMPLETE -> palette.tertiary
        else -> palette.primary
    }
    val activeColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(350),
        label = "gauge_active_color"
    )

    val displayVal = if (speedUnit == SpeedUnit.MB_PER_SEC) {
        animatedSpeedDisplay / 8.0
    } else {
        animatedSpeedDisplay.toDouble()
    }
    val unitText = if (speedUnit == SpeedUnit.MB_PER_SEC) "MB/s" else "Mbps"

    Box(
        modifier = modifier
            .widthIn(max = 330.dp)
            .fillMaxWidth()
            .aspectRatio(1f),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(10.dp)) {
            val diameter = minOf(size.width, size.height)
            val radius = diameter / 2f
            val center = Offset(size.width / 2f, size.height / 2f)
            val strokeWidth = when (gaugeStyle) {
                GaugeStyle.LIQUID_ARC -> diameter * 0.064f
                GaugeStyle.NEON_HALO -> diameter * 0.048f
                GaugeStyle.PRECISION_DIAL -> diameter * 0.036f
            }
            val arcRadius = radius - strokeWidth * 1.45f
            val arcTopLeft = Offset(center.x - arcRadius, center.y - arcRadius)
            val arcSize = Size(arcRadius * 2f, arcRadius * 2f)

            val startAngle = 135f
            val sweepTotal = 270f

            // Inner frosted glass centerpiece disc behind digits
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        activeColor.copy(alpha = if (isDark) 0.14f else 0.10f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = arcRadius * 0.72f
                ),
                radius = arcRadius * 0.72f,
                center = center
            )

            // Expanding light pulse waves during active test
            if (isTesting && extras.animationsEnabled) {
                for (ring in 0..1) {
                    val phaseOffset = (wavePulse + ring * 0.5f) % 1f
                    val ringRadius = arcRadius + strokeWidth * 0.5f + phaseOffset * (diameter * 0.095f)
                    val ringAlpha = (1f - phaseOffset) * 0.40f
                    drawCircle(
                        color = activeColor.copy(alpha = ringAlpha),
                        radius = ringRadius,
                        center = center,
                        style = Stroke(width = 3f)
                    )
                }
            }

            // Glass backing ring
            val trackColor = if (isDark) Color.White.copy(alpha = 0.09f) else Color(0xFF0F172A).copy(alpha = 0.09f)
            drawArc(
                color = trackColor,
                startAngle = startAngle,
                sweepAngle = sweepTotal,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Soft ambient arc aura
            if (animatedFraction > 0.01f) {
                val auraMultiplier = if (gaugeStyle == GaugeStyle.NEON_HALO) 2.3f else 1.55f
                drawArc(
                    color = activeColor.copy(alpha = if (gaugeStyle == GaugeStyle.NEON_HALO) 0.28f else 0.16f),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * animatedFraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth * auraMultiplier, cap = StrokeCap.Round)
                )
            }

            // Active Liquid Gradient Sweep
            if (animatedFraction > 0.005f) {
                drawArc(
                    brush = Brush.sweepGradient(
                        0.0f to palette.primary,
                        0.38f to activeColor,
                        0.75f to palette.secondary,
                        1.0f to palette.tertiary,
                        center = center
                    ),
                    startAngle = startAngle,
                    sweepAngle = sweepTotal * animatedFraction,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }

            // Precision ticks around outer rim
            val tickCount = if (gaugeStyle == GaugeStyle.PRECISION_DIAL) 36 else 24
            for (i in 0..tickCount) {
                val frac = i.toFloat() / tickCount
                val angleDeg = startAngle + frac * sweepTotal
                val angleRad = angleDeg * (PI / 180.0)
                val isMajor = i % 4 == 0
                val innerR = arcRadius - strokeWidth * (if (isMajor) 1.32f else 1.04f)
                val outerR = arcRadius - strokeWidth * 0.72f
                val p1 = Offset(
                    center.x + (innerR * cos(angleRad)).toFloat(),
                    center.y + (innerR * sin(angleRad)).toFloat()
                )
                val p2 = Offset(
                    center.x + (outerR * cos(angleRad)).toFloat(),
                    center.y + (outerR * sin(angleRad)).toFloat()
                )
                val lit = frac <= animatedFraction
                drawLine(
                    color = when {
                        lit -> activeColor.copy(alpha = if (isMajor) 0.98f else 0.70f)
                        isDark -> Color.White.copy(alpha = if (isMajor) 0.28f else 0.12f)
                        else -> Color(0xFF0F172A).copy(alpha = if (isMajor) 0.28f else 0.12f)
                    },
                    start = p1,
                    end = p2,
                    strokeWidth = if (isMajor) 3.5f else 1.8f,
                    cap = StrokeCap.Round
                )
            }

            // Floating outer-arc pointer + glowing tip orb (NEVER overlaps center speed numbers!)
            val pointerAngle = startAngle + sweepTotal * animatedFraction
            val pointerRad = pointerAngle * (PI / 180.0)
            val tipCenter = Offset(
                center.x + (arcRadius * cos(pointerRad)).toFloat(),
                center.y + (arcRadius * sin(pointerRad)).toFloat()
            )
            if (animatedFraction > 0.005f) {
                drawCircle(
                    color = activeColor.copy(alpha = 0.45f),
                    radius = strokeWidth * 0.85f,
                    center = tipCenter
                )
                drawCircle(
                    color = Color.White,
                    radius = strokeWidth * 0.38f,
                    center = tipCenter
                )
            }
            if (gaugeStyle != GaugeStyle.NEON_HALO && animatedFraction > 0.005f) {
                rotate(degrees = pointerAngle, pivot = center) {
                    val pointerPath = Path().apply {
                        moveTo(center.x + arcRadius * 0.88f, center.y)
                        lineTo(center.x + arcRadius * 0.67f, center.y - 4.5f)
                        lineTo(center.x + arcRadius * 0.67f, center.y + 4.5f)
                        close()
                    }
                    drawPath(
                        path = pointerPath,
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, activeColor, Color.White),
                            startX = center.x + arcRadius * 0.66f,
                            endX = center.x + arcRadius * 0.89f
                        )
                    )
                }
            }
        }

        // Center Speed Readout + Mini Live Waveform
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 42.dp)
        ) {
            Text(
                text = String.format(Locale.US, if (displayVal >= 100) "%.0f" else "%.1f", displayVal.coerceAtLeast(0.0)),
                style = MaterialTheme.typography.displayLarge.copy(
                    fontFamily = JetBrainsMonoFontFamily,
                    fontSize = 48.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unitText,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = activeColor
            )
            if (samples.size >= 2) {
                Spacer(modifier = Modifier.height(8.dp))
                MiniWaveformSparkline(
                    samples = samples.takeLast(26),
                    lineColor = activeColor,
                    modifier = Modifier
                        .fillMaxWidth(0.64f)
                        .height(26.dp)
                )
            }
        }
    }
}

@Composable
fun MiniWaveformSparkline(
    samples: List<SpeedSample>,
    lineColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        if (samples.size < 2) return@Canvas
        val maxSpeed = samples.maxOf { it.speedMbps }.coerceAtLeast(1.0)
        val stepX = size.width / (samples.size - 1).coerceAtLeast(1)

        val linePath = Path()
        val fillPath = Path()
        samples.forEachIndexed { index, sample ->
            val x = index * stepX
            val y = size.height - ((sample.speedMbps / maxSpeed).toFloat() * size.height * 0.88f) - size.height * 0.06f
            if (index == 0) {
                linePath.moveTo(x, y)
                fillPath.moveTo(x, size.height)
                fillPath.lineTo(x, y)
            } else {
                linePath.lineTo(x, y)
                fillPath.lineTo(x, y)
            }
        }
        fillPath.lineTo(size.width, size.height)
        fillPath.close()

        drawPath(
            path = fillPath,
            brush = Brush.verticalGradient(
                colors = listOf(lineColor.copy(alpha = 0.34f), Color.Transparent)
            )
        )
        drawPath(
            path = linePath,
            color = lineColor,
            style = Stroke(width = 3.5f, cap = StrokeCap.Round)
        )
    }
}
