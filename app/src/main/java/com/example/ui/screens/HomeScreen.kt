package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VideoCall
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalStrings
import com.example.model.AppPreferences
import com.example.model.LiveTestState
import com.example.model.NetworkTelemetry
import com.example.model.QualityCategoryScore
import com.example.model.QualityEvaluation
import com.example.model.QualityTier
import com.example.model.ServerStatus
import com.example.model.SpeedSample
import com.example.model.SpeedServer
import com.example.model.SpeedUnit
import com.example.model.TestPhase
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.SpeedometerGauge
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import java.util.Locale

@Composable
fun HomeScreen(
    liveState: LiveTestState,
    activeServer: SpeedServer?,
    telemetry: NetworkTelemetry,
    qualityEvaluation: QualityEvaluation?,
    preferences: AppPreferences,
    tiltOffset: Offset,
    onStartOrStopTest: () -> Unit,
    onOpenServers: () -> Unit,
    onVerifyServers: () -> Unit
) {
    val strings = LocalStrings.current
    val extras = LocalLiquidGlass.current
    val scrollState = rememberScrollState()

    val isRunning = liveState.phase == TestPhase.VERIFYING_SERVER ||
        liveState.phase == TestPhase.DNS_CHECK ||
        liveState.phase == TestPhase.PING_JITTER ||
        liveState.phase == TestPhase.DOWNLOAD ||
        liveState.phase == TestPhase.UPLOAD

    val phaseText = when (liveState.phase) {
        TestPhase.IDLE -> strings.phaseIdle
        TestPhase.VERIFYING_SERVER -> strings.phaseVerifyingServer
        TestPhase.DNS_CHECK -> strings.phaseDnsCheck
        TestPhase.PING_JITTER -> strings.phasePingJitter
        TestPhase.DOWNLOAD -> strings.phaseDownload
        TestPhase.UPLOAD -> strings.phaseUpload
        TestPhase.COMPLETE -> strings.phaseComplete
        TestPhase.CANCELLED -> strings.phaseCancelled
        TestPhase.ERROR -> liveState.errorMessage ?: strings.phaseError
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Top Brand + Connection Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.editionSubtitle,
                        style = MaterialTheme.typography.labelMedium,
                        color = extras.palette.primary
                    )
                }

                LiquidGlassCard(
                    shape = RoundedCornerShape(50),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    tiltOffset = tiltOffset
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Wifi,
                            contentDescription = strings.connectionType,
                            tint = if (telemetry.isConnected) StatusGreen else StatusRed,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = buildString {
                                append(telemetry.connectionType)
                                telemetry.isp?.let { append(" • ").append(it.take(16)) }
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Active Server Selector Pill
            LiquidGlassCard(
                shape = RoundedCornerShape(22.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                tiltOffset = tiltOffset,
                onClick = if (!isRunning) onOpenServers else null,
                modifier = Modifier.fillMaxWidth().testTag("active_server_card")
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(extras.palette.primary.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = strings.activeServerLabel,
                                tint = extras.palette.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = activeServer?.name ?: strings.noVerifiedServerMsg,
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subtitle = if (activeServer != null) {
                                val loc = "${activeServer.city}, ${activeServer.country}"
                                val pingLabel = activeServer.pingMs?.let { " • ${it} ms" } ?: when (activeServer.status) {
                                    ServerStatus.CHECKING -> " • ${strings.statusChecking}"
                                    ServerStatus.UNAVAILABLE -> " • ${strings.statusUnavailable}"
                                    else -> ""
                                }
                                "$loc$pingLabel"
                            } else strings.retryVerification
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    if (!isRunning) {
                        if (activeServer?.status != ServerStatus.AVAILABLE) {
                            LiquidGlassButton(
                                onClick = onVerifyServers,
                                shape = RoundedCornerShape(14.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("home_verify_button")
                            ) {
                                Text(strings.retryVerification, style = MaterialTheme.typography.labelMedium)
                            }
                        } else {
                            Text(
                                text = strings.changeServer,
                                style = MaterialTheme.typography.labelLarge,
                                color = extras.palette.primary
                            )
                        }
                    }
                }
            }

            // Failover / Error Notice
            AnimatedVisibility(
                visible = liveState.failoverNotice != null || liveState.phase == TestPhase.ERROR,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                val isErr = liveState.phase == TestPhase.ERROR
                LiquidGlassCard(
                    shape = RoundedCornerShape(18.dp),
                    accentTint = if (isErr) StatusRed else StatusAmber,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.Warning,
                            contentDescription = null,
                            tint = if (isErr) StatusRed else StatusAmber,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isErr) (liveState.errorMessage ?: strings.phaseError)
                            else (liveState.failoverNotice ?: ""),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            // Main Speedometer Gauge + GO Liquid Glass Button
            LiquidGlassCard(
                shape = RoundedCornerShape(32.dp),
                contentPadding = PaddingValues(18.dp),
                tiltOffset = tiltOffset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Phase pill & Progress
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(extras.palette.primary.copy(alpha = 0.16f))
                            .border(1.dp, extras.palette.primary.copy(alpha = 0.28f), RoundedCornerShape(50))
                            .padding(horizontal = 14.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = when (liveState.phase) {
                                TestPhase.COMPLETE -> Icons.Rounded.CheckCircle
                                TestPhase.ERROR -> Icons.Rounded.Warning
                                else -> Icons.Rounded.Speed
                            },
                            contentDescription = null,
                            tint = extras.palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = phaseText,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    if (isRunning) {
                        Spacer(modifier = Modifier.height(10.dp))
                        LinearProgressIndicator(
                            progress = { liveState.progress.coerceIn(0f, 1f) },
                            modifier = Modifier
                                .fillMaxWidth(0.76f)
                                .height(5.dp)
                                .clip(RoundedCornerShape(50)),
                            color = extras.palette.primary,
                            trackColor = extras.palette.primary.copy(alpha = 0.18f)
                        )
                    }

                    Spacer(modifier = Modifier.height(6.dp))

                    val gaugeSamples = when (liveState.phase) {
                        TestPhase.UPLOAD -> liveState.uploadSamples
                        else -> liveState.downloadSamples
                    }

                    SpeedometerGauge(
                        speedMbps = liveState.currentSpeedMbps,
                        phase = liveState.phase,
                        gaugeStyle = preferences.gaugeStyle,
                        speedUnit = preferences.speedUnit,
                        samples = gaugeSamples
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    GoLiquidGlassButton(
                        isRunning = isRunning,
                        isComplete = liveState.phase == TestPhase.COMPLETE,
                        label = when {
                            isRunning -> strings.stopButton
                            liveState.phase == TestPhase.COMPLETE -> strings.testAgainButton
                            else -> strings.goButton
                        },
                        animationsEnabled = preferences.animationsEnabled,
                        onClick = onStartOrStopTest
                    )
                }
            }

            // Primary Download / Upload Hero Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                ThroughputCard(
                    title = strings.downloadLabel,
                    mbps = liveState.downloadMbps,
                    unit = preferences.speedUnit,
                    icon = Icons.Rounded.ArrowDownward,
                    accent = extras.palette.downloadGlow,
                    tiltOffset = tiltOffset,
                    modifier = Modifier.weight(1f)
                )
                ThroughputCard(
                    title = strings.uploadLabel,
                    mbps = liveState.uploadMbps,
                    unit = preferences.speedUnit,
                    icon = Icons.Rounded.ArrowUpward,
                    accent = extras.palette.uploadGlow,
                    tiltOffset = tiltOffset,
                    modifier = Modifier.weight(1f)
                )
            }

            // Secondary Latency, Jitter, Packet Loss Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniDiagnosticCard(
                    label = strings.pingLabel,
                    value = formatMs(liveState.pingMs),
                    accent = extras.palette.primary,
                    tiltOffset = tiltOffset,
                    modifier = Modifier.weight(1f)
                )
                MiniDiagnosticCard(
                    label = strings.jitterLabel,
                    value = formatMs(liveState.jitterMs),
                    accent = extras.palette.secondary,
                    tiltOffset = tiltOffset,
                    modifier = Modifier.weight(1f)
                )
                MiniDiagnosticCard(
                    label = strings.packetLossLabel,
                    value = String.format(Locale.US, "%.1f %%", liveState.packetLossPercent),
                    accent = extras.palette.tertiary,
                    tiltOffset = tiltOffset,
                    modifier = Modifier.weight(1f)
                )
            }

            // Idle vs Loaded Latency + Independent 1.1.1.1 DNS Card
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                contentPadding = PaddingValues(16.dp),
                tiltOffset = tiltOffset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        LatencyColumn(strings.idleLatencyLabel, formatMs(liveState.idleLatencyMs))
                        LatencyColumn(strings.dlLoadedLabel, formatMs(liveState.downloadLoadedLatencyMs))
                        LatencyColumn(strings.ulLoadedLabel, formatMs(liveState.uploadLoadedLatencyMs))
                        LatencyColumn(strings.dnsResponseLabel, formatMs(liveState.dnsResponseMs))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(extras.palette.primary.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Dns,
                            contentDescription = null,
                            tint = extras.palette.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = strings.dnsSeparateNote,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Dual Throughput Live Chart
            if (liveState.downloadSamples.size >= 2 || liveState.uploadSamples.size >= 2) {
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(16.dp),
                    tiltOffset = tiltOffset,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column {
                        Text(
                            text = strings.liveThroughputTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        DualThroughputChart(
                            downloadSamples = liveState.downloadSamples,
                            uploadSamples = liveState.uploadSamples,
                            dlColor = extras.palette.downloadGlow,
                            ulColor = extras.palette.uploadGlow,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp)
                        )
                    }
                }
            }

            // Smart Connection Quality Evaluation
            if (qualityEvaluation != null) {
                SmartQualityCard(
                    evaluation = qualityEvaluation,
                    tiltOffset = tiltOffset
                )
            }

            // Clearance above the floating Liquid Glass bottom bar
            Spacer(modifier = Modifier.height(116.dp))
        }
    }
}

@Composable
private fun GoLiquidGlassButton(
    isRunning: Boolean,
    isComplete: Boolean,
    label: String,
    animationsEnabled: Boolean,
    onClick: () -> Unit
) {
    val extras = LocalLiquidGlass.current
    val infinite = rememberInfiniteTransition(label = "go_halo")
    val angle by if (animationsEnabled) {
        infinite.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = if (isRunning) 1600 else 5500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "go_rotation"
        )
    } else {
        remember { mutableFloatStateOf(0f) }
    }

    val buttonAccent by animateColorAsState(
        targetValue = if (isRunning) StatusRed else extras.palette.primary,
        animationSpec = tween(250),
        label = "go_accent"
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier.size(118.dp)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            rotate(angle) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            buttonAccent.copy(alpha = 0.0f),
                            buttonAccent.copy(alpha = 0.90f),
                            extras.palette.secondary.copy(alpha = 0.65f),
                            Color.White.copy(alpha = 0.85f),
                            buttonAccent.copy(alpha = 0.0f)
                        )
                    ),
                    radius = size.minDimension / 2f - 4f,
                    style = Stroke(width = 5.5f)
                )
            }
            rotate(-angle * 0.6f) {
                drawCircle(
                    brush = Brush.sweepGradient(
                        listOf(
                            Color.Transparent,
                            extras.palette.tertiary.copy(alpha = 0.55f),
                            Color.Transparent
                        )
                    ),
                    radius = size.minDimension / 2f - 10f,
                    style = Stroke(width = 2.5f)
                )
            }
        }

        LiquidGlassButton(
            onClick = onClick,
            shape = CircleShape,
            filled = true,
            accentColor = buttonAccent,
            contentPadding = PaddingValues(0.dp),
            modifier = Modifier
                .size(94.dp)
                .testTag("go_speedtest_button")
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    imageVector = when {
                        isRunning -> Icons.Rounded.Stop
                        isComplete -> Icons.Rounded.Refresh
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = label,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    ),
                    color = Color.White
                )
            }
        }
    }
}

@Composable
private fun ThroughputCard(
    title: String,
    mbps: Double,
    unit: SpeedUnit,
    icon: ImageVector,
    accent: Color,
    tiltOffset: Offset,
    modifier: Modifier = Modifier
) {
    val valNum = if (unit == SpeedUnit.MB_PER_SEC) mbps / 8.0 else mbps
    val unitStr = if (unit == SpeedUnit.MB_PER_SEC) "MB/s" else "Mbps"

    LiquidGlassCard(
        shape = RoundedCornerShape(22.dp),
        accentTint = accent,
        tiltOffset = tiltOffset,
        contentPadding = PaddingValues(14.dp),
        modifier = modifier
    ) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = if (mbps <= 0.0) "--" else String.format(Locale.US, "%.1f", valNum),
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontFamily = JetBrainsMonoFontFamily,
                        fontWeight = FontWeight.Bold
                    ),
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = unitStr,
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    modifier = Modifier.padding(bottom = 3.dp)
                )
            }
        }
    }
}

@Composable
private fun MiniDiagnosticCard(
    label: String,
    value: String,
    accent: Color,
    tiltOffset: Offset,
    modifier: Modifier = Modifier
) {
    LiquidGlassCard(
        shape = RoundedCornerShape(18.dp),
        accentTint = accent,
        tiltOffset = tiltOffset,
        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 12.dp),
        modifier = modifier
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun LatencyColumn(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun DualThroughputChart(
    downloadSamples: List<SpeedSample>,
    uploadSamples: List<SpeedSample>,
    dlColor: Color,
    ulColor: Color,
    modifier: Modifier = Modifier
) {
    val isDark = LocalLiquidGlass.current.isDark
    Canvas(modifier = modifier) {
        val allMax = maxOf(
            downloadSamples.maxOfOrNull { it.speedMbps } ?: 1.0,
            uploadSamples.maxOfOrNull { it.speedMbps } ?: 1.0,
            1.0
        )

        val gridColor = if (isDark) Color.White.copy(alpha = 0.08f) else Color.Black.copy(alpha = 0.08f)
        for (i in 1..3) {
            val y = size.height * (i / 4f)
            drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.5f)
        }

        fun drawSeries(samples: List<SpeedSample>, color: Color) {
            if (samples.size < 2) return
            val path = Path()
            val fill = Path()
            val stepX = size.width / (samples.size - 1).coerceAtLeast(1)
            samples.forEachIndexed { idx, s ->
                val x = idx * stepX
                val y = size.height - ((s.speedMbps / allMax).toFloat() * size.height * 0.88f) - size.height * 0.06f
                if (idx == 0) {
                    path.moveTo(x, y)
                    fill.moveTo(x, size.height)
                    fill.lineTo(x, y)
                } else {
                    path.lineTo(x, y)
                    fill.lineTo(x, y)
                }
            }
            fill.lineTo(size.width, size.height)
            fill.close()
            drawPath(
                path = fill,
                brush = Brush.verticalGradient(listOf(color.copy(alpha = 0.25f), Color.Transparent))
            )
            drawPath(path = path, color = color, style = Stroke(width = 4f, cap = StrokeCap.Round))
        }

        drawSeries(downloadSamples, dlColor)
        drawSeries(uploadSamples, ulColor)
    }
}

@Composable
fun SmartQualityCard(
    evaluation: QualityEvaluation,
    tiltOffset: Offset
) {
    val strings = LocalStrings.current
    val extras = LocalLiquidGlass.current

    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        contentPadding = PaddingValues(16.dp),
        tiltOffset = tiltOffset,
        modifier = Modifier.fillMaxWidth().testTag("quality_evaluation_card")
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.NetworkCheck,
                        contentDescription = null,
                        tint = extras.palette.primary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.qualityTitle,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                QualityBadge(tier = evaluation.overallTier, score = evaluation.overallScore)
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QualityItemTile(
                        title = strings.qualityGaming,
                        category = evaluation.gaming,
                        icon = Icons.Rounded.SportsEsports,
                        modifier = Modifier.weight(1f)
                    )
                    QualityItemTile(
                        title = strings.qualityStreaming,
                        category = evaluation.streaming,
                        icon = Icons.Rounded.Movie,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QualityItemTile(
                        title = strings.qualityVideoCalls,
                        category = evaluation.videoCalls,
                        icon = Icons.Rounded.VideoCall,
                        modifier = Modifier.weight(1f)
                    )
                    QualityItemTile(
                        title = strings.qualityBrowsing,
                        category = evaluation.browsing,
                        icon = Icons.Rounded.Language,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            Text(
                text = strings.qualityDisclaimer,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun QualityItemTile(
    title: String,
    category: QualityCategoryScore,
    icon: ImageVector,
    modifier: Modifier = Modifier
) {
    val tierColor = colorForTier(category.tier)
    val isDark = LocalLiquidGlass.current.isDark
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(if (isDark) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.04f))
            .border(1.dp, tierColor.copy(alpha = 0.28f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = tierColor, modifier = Modifier.size(18.dp))
            Text(
                text = "${category.scorePercent}%",
                style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
                color = tierColor
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = category.detailHint,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun QualityBadge(tier: QualityTier, score: Int) {
    val strings = LocalStrings.current
    val color = colorForTier(tier)
    val label = when (tier) {
        QualityTier.EXCELLENT -> strings.qualityExcellent
        QualityTier.GOOD -> strings.qualityGood
        QualityTier.FAIR -> strings.qualityFair
        QualityTier.POOR -> strings.qualityPoor
    }
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(color.copy(alpha = 0.18f))
            .border(1.dp, color.copy(alpha = 0.55f), RoundedCornerShape(50))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    ) {
        Text(
            text = "$label • $score%",
            style = MaterialTheme.typography.labelMedium,
            color = color
        )
    }
}

private fun colorForTier(tier: QualityTier): Color = when (tier) {
    QualityTier.EXCELLENT -> StatusGreen
    QualityTier.GOOD -> Color(0xFF38BDF8)
    QualityTier.FAIR -> StatusAmber
    QualityTier.POOR -> StatusRed
}

private fun formatMs(ms: Double): String =
    if (ms <= 0.0) "--" else String.format(Locale.US, "%.1f ms", ms)
