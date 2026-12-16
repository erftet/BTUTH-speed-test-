package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.SpeedUnit
import com.example.model.TestResult
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.StatusRed
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ResultsScreen(
    results: List<TestResult>,
    speedUnit: SpeedUnit,
    tiltOffset: Offset,
    onDeleteResult: (Long) -> Unit,
    onClearAll: () -> Unit,
    onExportCsv: () -> Unit,
    onExportJson: () -> Unit,
    onShareImage: (TestResult) -> Unit
) {
    val strings = LocalStrings.current
    val extras = LocalLiquidGlass.current
    var compareMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<Long>() }
    var showClearDialog by remember { mutableStateOf(false) }

    val bestDl = results.maxOfOrNull { it.downloadMbps } ?: 0.0
    val bestUl = results.maxOfOrNull { it.uploadMbps } ?: 0.0
    val avgDl = if (results.isNotEmpty()) results.map { it.downloadMbps }.average() else 0.0
    val avgUl = if (results.isNotEmpty()) results.map { it.uploadMbps }.average() else 0.0

    val dateFormatter = remember { SimpleDateFormat("MMM dd, HH:mm", Locale.getDefault()) }

    if (showClearDialog) {
        AlertDialog(
            onDismissRequest = { showClearDialog = false },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            confirmButton = {
                TextButton(onClick = {
                    onClearAll()
                    selectedIds.clear()
                    showClearDialog = false
                }) {
                    Text(strings.confirm, color = StatusRed)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearDialog = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(top = 12.dp, bottom = 118.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Column(modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()) {
                Text(
                    text = strings.resultsTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                // Summary Stats Glass Card
                LiquidGlassCard(
                    shape = RoundedCornerShape(24.dp),
                    tiltOffset = tiltOffset,
                    contentPadding = PaddingValues(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryStat(strings.totalTestsLabel, results.size.toString(), extras.palette.primary)
                            SummaryStat(strings.bestDownloadLabel, formatSpeed(bestDl, speedUnit), extras.palette.downloadGlow)
                            SummaryStat(strings.bestUploadLabel, formatSpeed(bestUl, speedUnit), extras.palette.uploadGlow)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            SummaryStat(strings.avgDownloadLabel, formatSpeed(avgDl, speedUnit), MaterialTheme.colorScheme.onSurface)
                            SummaryStat(strings.avgUploadLabel, formatSpeed(avgUl, speedUnit), MaterialTheme.colorScheme.onSurface)
                        }
                    }
                }
            }
        }

        if (results.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    LiquidGlassButton(
                        onClick = {
                            compareMode = !compareMode
                            if (!compareMode) selectedIds.clear()
                        },
                        filled = compareMode,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("compare_mode_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CompareArrows, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = if (compareMode) strings.exitCompare else strings.compareSelected,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1
                            )
                        }
                    }
                    LiquidGlassButton(
                        onClick = onExportCsv,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("export_csv_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(strings.exportCsv, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                        }
                    }
                    LiquidGlassButton(
                        onClick = onExportJson,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier.weight(1f).testTag("export_json_button")
                    ) {
                        Text(strings.exportJson, style = MaterialTheme.typography.labelMedium, maxLines = 1)
                    }
                    IconButton(
                        onClick = { showClearDialog = true },
                        modifier = Modifier.testTag("clear_all_results_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteSweep,
                            contentDescription = strings.deleteAll,
                            tint = StatusRed,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                }
            }
        }

        if (compareMode) {
            item {
                val compared = selectedIds.mapNotNull { id -> results.find { it.id == id } }
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    accentTint = extras.palette.secondary,
                    tiltOffset = tiltOffset,
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                ) {
                    if (compared.size < 2) {
                        Text(
                            text = "${strings.selectTwoHint} (${compared.size}/2)",
                            style = MaterialTheme.typography.bodyMedium,
                            color = extras.palette.primary
                        )
                    } else {
                        val a = compared[0]
                        val b = compared[1]
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(strings.compareTitle, style = MaterialTheme.typography.titleMedium)
                            CompareRow(strings.downloadLabel, formatSpeed(a.downloadMbps, speedUnit), formatSpeed(b.downloadMbps, speedUnit))
                            CompareRow(strings.uploadLabel, formatSpeed(a.uploadMbps, speedUnit), formatSpeed(b.uploadMbps, speedUnit))
                            CompareRow(strings.pingLabel, "${a.pingMs} ms", "${b.pingMs} ms")
                            CompareRow(strings.jitterLabel, "${a.jitterMs} ms", "${b.jitterMs} ms")
                            CompareRow(strings.dlLoadedLabel, "${a.downloadLoadedLatencyMs} ms", "${b.downloadLoadedLatencyMs} ms")
                            CompareRow(strings.dnsResponseLabel, "${a.dnsResponseMs} ms", "${b.dnsResponseMs} ms")
                        }
                    }
                }
            }
        }

        if (results.isEmpty()) {
            item {
                LiquidGlassCard(
                    shape = RoundedCornerShape(26.dp),
                    tiltOffset = tiltOffset,
                    contentPadding = PaddingValues(28.dp),
                    modifier = Modifier.widthIn(max = 640.dp).fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = null,
                            tint = extras.palette.primary,
                            modifier = Modifier.size(44.dp)
                        )
                        Text(strings.emptyResultsTitle, style = MaterialTheme.typography.titleLarge)
                        Text(
                            text = strings.emptyResultsBody,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            items(results, key = { it.id }) { item ->
                val isSelected = selectedIds.contains(item.id)
                LiquidGlassCard(
                    shape = RoundedCornerShape(22.dp),
                    accentTint = if (isSelected) extras.palette.primary else null,
                    tiltOffset = tiltOffset,
                    onClick = if (compareMode) {
                        {
                            if (isSelected) {
                                selectedIds.remove(item.id)
                            } else {
                                if (selectedIds.size >= 2) selectedIds.removeAt(0)
                                selectedIds.add(item.id)
                            }
                        }
                    } else null,
                    modifier = Modifier
                        .widthIn(max = 640.dp)
                        .fillMaxWidth()
                        .then(
                            if (isSelected) Modifier.border(2.dp, extras.palette.primary, RoundedCornerShape(22.dp))
                            else Modifier
                        )
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.serverName,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${item.connectionType} • ${dateFormatter.format(Date(item.timestamp))}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row {
                                IconButton(
                                    onClick = { onShareImage(item) },
                                    modifier = Modifier.testTag("share_result_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = strings.shareImage,
                                        tint = extras.palette.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = { onDeleteResult(item.id) },
                                    modifier = Modifier.testTag("delete_result_${item.id}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Delete,
                                        contentDescription = strings.deleteAll,
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            SummaryStat(strings.downloadLabel, formatSpeed(item.downloadMbps, speedUnit), extras.palette.downloadGlow)
                            SummaryStat(strings.uploadLabel, formatSpeed(item.uploadMbps, speedUnit), extras.palette.uploadGlow)
                            SummaryStat(strings.pingLabel, "${item.pingMs} ms", MaterialTheme.colorScheme.onSurface)
                            SummaryStat(strings.jitterLabel, "${item.jitterMs} ms", MaterialTheme.colorScheme.onSurfaceVariant)
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.dlLoadedLabel}: ${item.downloadLoadedLatencyMs}ms",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "${strings.packetLossLabel}: ${item.packetLossPercent}%",
                                style = MaterialTheme.typography.labelSmall
                            )
                            Text(
                                text = "DNS: ${item.dnsResponseMs}ms",
                                style = MaterialTheme.typography.labelSmall
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, color: Color) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontFamily = JetBrainsMonoFontFamily),
            color = color
        )
    }
}

@Composable
private fun CompareRow(metric: String, valA: String, valB: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(valA, style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily), modifier = Modifier.weight(1f))
        Text(
            text = metric,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Text(
            text = valB,
            style = MaterialTheme.typography.labelLarge.copy(fontFamily = JetBrainsMonoFontFamily),
            modifier = Modifier.weight(1f)
        )
    }
}

private fun formatSpeed(mbps: Double, unit: SpeedUnit): String {
    if (mbps <= 0.0) return "--"
    val v = if (unit == SpeedUnit.MB_PER_SEC) mbps / 8.0 else mbps
    val u = if (unit == SpeedUnit.MB_PER_SEC) "MB/s" else "Mbps"
    return String.format(Locale.US, "%.1f %s", v, u)
}
