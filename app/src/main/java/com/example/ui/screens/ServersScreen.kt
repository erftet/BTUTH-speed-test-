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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.ServerProvider
import com.example.model.ServerStatus
import com.example.model.SpeedServer
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.StatusAmber
import com.example.ui.theme.StatusGreen
import com.example.ui.theme.StatusRed
import kotlinx.coroutines.launch

@Composable
fun ServersScreen(
    servers: List<SpeedServer>,
    activeServer: SpeedServer?,
    autoSelectBest: Boolean,
    isVerifying: Boolean,
    tiltOffset: Offset,
    onToggleAutoBest: (Boolean) -> Unit,
    onVerifyAll: () -> Unit,
    onSelectServer: (SpeedServer) -> Unit,
    onDeleteCustomServer: (String) -> Unit,
    onAddCustomServer: suspend (
        name: String,
        city: String,
        country: String,
        provider: ServerProvider,
        baseUrl: String,
        pingUrl: String,
        downloadUrl: String,
        uploadUrl: String
    ) -> Result<SpeedServer>
) {
    val strings = LocalStrings.current
    val extras = LocalLiquidGlass.current
    var showAddDialog by remember { mutableStateOf(false) }

    if (showAddDialog) {
        AddCustomServerDialog(
            onDismiss = { showAddDialog = false },
            onSubmit = onAddCustomServer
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
                    text = strings.serversTitle,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(10.dp))

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LiquidGlassButton(
                        onClick = onVerifyAll,
                        enabled = !isVerifying,
                        filled = true,
                        modifier = Modifier.weight(1f).testTag("verify_all_servers_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (isVerifying) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(16.dp),
                                    strokeWidth = 2.dp,
                                    color = Color.White
                                )
                            } else {
                                Icon(Icons.Rounded.Refresh, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (isVerifying) strings.verifyingNow else strings.verifyAllServers,
                                color = Color.White,
                                style = MaterialTheme.typography.labelLarge
                            )
                        }
                    }

                    LiquidGlassButton(
                        onClick = { showAddDialog = true },
                        modifier = Modifier.weight(1f).testTag("add_custom_server_button")
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(strings.addCustomServer, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                LiquidGlassCard(
                    shape = RoundedCornerShape(20.dp),
                    tiltOffset = tiltOffset,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.autoBestServerToggle,
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier.weight(1f).padding(end = 8.dp)
                        )
                        Switch(
                            checked = autoSelectBest,
                            onCheckedChange = onToggleAutoBest
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = strings.serverHonestyNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        val sortedServers = servers.sortedWith(
            compareBy<SpeedServer> {
                when (it.status) {
                    ServerStatus.AVAILABLE -> 0
                    ServerStatus.CHECKING -> 1
                    ServerStatus.UNCHECKED -> 2
                    ServerStatus.UNAVAILABLE -> 3
                }
            }.thenBy { it.pingMs ?: Double.MAX_VALUE }
        )

        items(sortedServers, key = { it.id }) { server ->
            val isSelected = activeServer?.id == server.id
            val statusColor = when (server.status) {
                ServerStatus.AVAILABLE -> StatusGreen
                ServerStatus.CHECKING -> extras.palette.primary
                ServerStatus.UNCHECKED -> StatusAmber
                ServerStatus.UNAVAILABLE -> StatusRed
            }
            val statusText = when (server.status) {
                ServerStatus.AVAILABLE -> strings.statusAvailable
                ServerStatus.CHECKING -> strings.statusChecking
                ServerStatus.UNCHECKED -> strings.statusUnchecked
                ServerStatus.UNAVAILABLE -> strings.statusUnavailable
            }

            LiquidGlassCard(
                shape = RoundedCornerShape(22.dp),
                accentTint = if (isSelected) extras.palette.primary else null,
                tiltOffset = tiltOffset,
                onClick = if (server.status == ServerStatus.AVAILABLE) {
                    { onSelectServer(server) }
                } else null,
                modifier = Modifier
                    .widthIn(max = 640.dp)
                    .fillMaxWidth()
                    .then(
                        if (isSelected) Modifier.border(2.dp, extras.palette.primary, RoundedCornerShape(22.dp))
                        else Modifier
                    )
                    .testTag("server_item_${server.id}")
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
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(statusColor.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Rounded.CheckCircle else Icons.Rounded.Storage,
                                contentDescription = null,
                                tint = if (isSelected) extras.palette.primary else statusColor,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = server.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "${server.city}, ${server.country} • ${server.provider.name}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = statusText,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = statusColor
                                )
                                server.pingMs?.let { ping ->
                                    Text(
                                        text = "${ping} ms",
                                        style = MaterialTheme.typography.labelMedium.copy(fontFamily = JetBrainsMonoFontFamily)
                                    )
                                }
                                if (server.isCustom) {
                                    Text(
                                        text = strings.customServerBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = extras.palette.secondary
                                    )
                                }
                            }
                        }
                    }

                    if (server.isCustom) {
                        IconButton(onClick = { onDeleteCustomServer(server.id) }) {
                            Icon(
                                imageVector = Icons.Rounded.Delete,
                                contentDescription = "Delete server",
                                tint = StatusRed
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AddCustomServerDialog(
    onDismiss: () -> Unit,
    onSubmit: suspend (
        name: String,
        city: String,
        country: String,
        provider: ServerProvider,
        baseUrl: String,
        pingUrl: String,
        downloadUrl: String,
        uploadUrl: String
    ) -> Result<SpeedServer>
) {
    val strings = LocalStrings.current
    val scope = rememberCoroutineScope()

    var provider by remember { mutableStateOf(ServerProvider.LIBRESPEED) }
    var name by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("") }
    var country by remember { mutableStateOf("") }
    var baseUrl by remember { mutableStateOf("https://") }
    var pingUrl by remember { mutableStateOf("https://") }
    var dlUrl by remember { mutableStateOf("https://") }
    var ulUrl by remember { mutableStateOf("https://") }
    var isSaving by remember { mutableStateOf(false) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = { if (!isSaving) onDismiss() },
        title = { Text(strings.serverFormTitle) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = provider == ServerProvider.LIBRESPEED,
                        onClick = { provider = ServerProvider.LIBRESPEED },
                        label = { Text("LibreSpeed") }
                    )
                    FilterChip(
                        selected = provider == ServerProvider.CUSTOM,
                        onClick = { provider = ServerProvider.CUSTOM },
                        label = { Text("Custom HTTP") }
                    )
                }

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text(strings.serverNameHint) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = city,
                        onValueChange = { city = it },
                        label = { Text(strings.serverCityHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = country,
                        onValueChange = { country = it },
                        label = { Text(strings.serverCountryHint) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                if (provider == ServerProvider.LIBRESPEED) {
                    OutlinedTextField(
                        value = baseUrl,
                        onValueChange = { baseUrl = it },
                        label = { Text(strings.serverBaseUrlHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    OutlinedTextField(
                        value = pingUrl,
                        onValueChange = { pingUrl = it },
                        label = { Text(strings.serverPingUrlHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = dlUrl,
                        onValueChange = { dlUrl = it },
                        label = { Text(strings.serverDownloadUrlHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = ulUrl,
                        onValueChange = { ulUrl = it },
                        label = { Text(strings.serverUploadUrlHint) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Text(
                    text = strings.serverHttpsHint,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                errorMsg?.let { err ->
                    Text(
                        text = err,
                        style = MaterialTheme.typography.bodyMedium,
                        color = StatusRed
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = !isSaving,
                onClick = {
                    scope.launch {
                        isSaving = true
                        errorMsg = null
                        val res = onSubmit(name, city, country, provider, baseUrl, pingUrl, dlUrl, ulUrl)
                        isSaving = false
                        res.onSuccess { onDismiss() }
                            .onFailure { errorMsg = it.localizedMessage ?: strings.serverVerifyFailed }
                    }
                }
            ) {
                Text(if (isSaving) strings.verifyingNow else strings.serverVerifyAndSave)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSaving, onClick = onDismiss) {
                Text(strings.cancel)
            }
        }
    )
}
