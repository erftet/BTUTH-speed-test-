package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Dns
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Router
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.DnsBenchmarkResult
import com.example.model.NetworkTelemetry
import com.example.model.TransportKind
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed

@Composable
fun NetworkInfoScreen(
    telemetry: NetworkTelemetry,
    dnsBenchmark: DnsBenchmarkResult,
    allowPublicIpLookup: Boolean,
    tiltOffset: Offset,
    onRefreshNetwork: () -> Unit,
    onRunDnsBenchmark: () -> Unit
) {
    val strings = LocalStrings.current
    val extras = LocalLiquidGlass.current
    val scrollState = rememberScrollState()

    val statusText = when {
        telemetry.isConnected && telemetry.isValidatedInternet -> strings.connectedOnline
        telemetry.isConnected -> strings.connectedNoInternet
        else -> strings.disconnectedOffline
    }
    val statusColor = when {
        telemetry.isConnected && telemetry.isValidatedInternet -> StatusGreen
        telemetry.isConnected -> StatusAmber
        else -> StatusRed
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
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = strings.networkTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                LiquidGlassButton(
                    onClick = onRefreshNetwork,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("refresh_network_button")
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Refresh, contentDescription = strings.refreshNetwork, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(strings.refreshNetwork, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }

            // Independent 1.1.1.1 DNS Benchmark Card
            LiquidGlassCard(
                shape = RoundedCornerShape(24.dp),
                accentTint = extras.palette.primary,
                tiltOffset = tiltOffset,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Dns, contentDescription = null, tint = extras.palette.primary)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(strings.dnsBenchmarkTitle, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    text = strings.dnsIndependentBadge,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = extras.palette.primary
                                )
                            }
                        }

                        LiquidGlassButton(
                            onClick = onRunDnsBenchmark,
                            filled = true,
                            enabled = !dnsBenchmark.isRunning,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("run_dns_benchmark_button")
                        ) {
                            if (dnsBenchmark.isRunning) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = Color.White)
                            } else {
                                Text(strings.runDnsBenchmark, color = Color.White, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(extras.palette.primary.copy(alpha = 0.10f))
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("1.1.1.1 DoH", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = dnsBenchmark.responseMs?.let { "$it ms" } ?: (dnsBenchmark.error ?: "--"),
                                style = MaterialTheme.typography.titleLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                            )
                        }
                        dnsBenchmark.minMs?.let { min ->
                            Column(horizontalAlignment = Alignment.End) {
                                Text("Min / Max", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(
                                    text = "$min / ${dnsBenchmark.maxMs ?: min} ms",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontFamily = JetBrainsMonoFontFamily)
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.dnsSeparateNote,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Connection & Public Metadata Card
            TelemetrySectionCard(
                title = strings.connectionStatus,
                icon = Icons.Rounded.Public,
                tiltOffset = tiltOffset
            ) {
                TelemetryRow(strings.connectionStatus, statusText, valueColor = statusColor)
                TelemetryRow(strings.connectionType, telemetry.connectionType)
                TelemetryRow(strings.meteredLabel, if (telemetry.isMetered) strings.yesLabel else strings.noLabel)
                if (!allowPublicIpLookup) {
                    TelemetryRow(strings.publicIpLabel, strings.ipLookupDisabled)
                } else if (telemetry.isLoadingPublicMeta) {
                    TelemetryRow(strings.publicIpLabel, "...")
                } else {
                    TelemetryRow(strings.publicIpLabel, telemetry.publicIp ?: strings.unavailableByOs, mono = true)
                    TelemetryRow(strings.ispLabel, telemetry.isp ?: strings.unavailableByOs)
                    val loc = listOfNotNull(telemetry.city, telemetry.country).joinToString(", ")
                    TelemetryRow(
                        strings.approxLocationLabel,
                        loc.ifBlank { strings.unavailableByOs }
                    )
                }
            }

            // Wi-Fi Radio Card (only shown with real values when on Wi-Fi)
            if (telemetry.transportKind == TransportKind.WIFI) {
                TelemetrySectionCard(
                    title = "Wi-Fi Radio",
                    icon = Icons.Rounded.Wifi,
                    tiltOffset = tiltOffset
                ) {
                    TelemetryRow(strings.wifiBandFreq, telemetry.wifiBandLabel ?: strings.unavailableByOs)
                    val sigText = if (telemetry.wifiSignalDbm != null && telemetry.wifiSignalPercent != null) {
                        "${telemetry.wifiSignalDbm} dBm (${telemetry.wifiSignalPercent}%)"
                    } else strings.unavailableByOs
                    TelemetryRow(strings.wifiSignalStrength, sigText, mono = telemetry.wifiSignalDbm != null)
                    TelemetryRow(
                        strings.linkSpeedLabel,
                        telemetry.linkSpeedMbps?.let { "$it Mbps" } ?: strings.unavailableByOs,
                        mono = telemetry.linkSpeedMbps != null
                    )
                }
            }

            // Local Routing, DNS, IPv4 / IPv6
            TelemetrySectionCard(
                title = "IP & DNS Routing",
                icon = Icons.Rounded.Router,
                tiltOffset = tiltOffset
            ) {
                TelemetryRow(
                    strings.dnsServersLabel,
                    telemetry.dnsServers.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: strings.unavailableByOs,
                    mono = telemetry.dnsServers.isNotEmpty()
                )
                TelemetryRow(
                    strings.ipv4Label,
                    telemetry.ipv4Addresses.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: strings.unavailableByOs,
                    mono = telemetry.ipv4Addresses.isNotEmpty()
                )
                TelemetryRow(
                    strings.ipv6Label,
                    telemetry.ipv6Addresses.takeIf { it.isNotEmpty() }?.joinToString("\n") ?: strings.unavailableByOs,
                    mono = telemetry.ipv6Addresses.isNotEmpty()
                )
            }

            Spacer(modifier = Modifier.height(116.dp))
        }
    }
}

@Composable
private fun TelemetrySectionCard(
    title: String,
    icon: ImageVector,
    tiltOffset: Offset,
    content: @Composable () -> Unit
) {
    val extras = LocalLiquidGlass.current
    LiquidGlassCard(
        shape = RoundedCornerShape(24.dp),
        tiltOffset = tiltOffset,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = extras.palette.primary, modifier = Modifier.size(20.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text(title, style = MaterialTheme.typography.titleMedium)
            }
            content()
        }
    }
}

@Composable
private fun TelemetryRow(
    label: String,
    value: String,
    valueColor: Color = MaterialTheme.colorScheme.onSurface,
    mono: Boolean = false
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Top
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.weight(0.42f)
            )
            Text(
                text = value,
                style = if (mono) {
                    MaterialTheme.typography.bodyMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                } else {
                    MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium)
                },
                color = valueColor,
                modifier = Modifier.weight(0.58f)
            )
        }
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
    }
}
