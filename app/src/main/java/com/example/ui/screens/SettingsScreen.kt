package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.i18n.LocalStrings
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.GaugeStyle
import com.example.model.SpeedUnit
import com.example.model.ThemeMode
import com.example.ui.components.LiquidGlassButton
import com.example.ui.components.LiquidGlassCard
import com.example.ui.theme.LocalLiquidGlass
import com.example.ui.theme.StatusRed
import com.example.ui.theme.paletteFor

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    tiltOffset: Offset,
    onLanguageChange: (AppLanguage) -> Unit,
    onSpeedUnitChange: (SpeedUnit) -> Unit,
    onThemeModeChange: (ThemeMode) -> Unit,
    onAccentPaletteChange: (AccentPalette) -> Unit,
    onGaugeStyleChange: (GaugeStyle) -> Unit,
    onGlassEffectsChange: (Boolean) -> Unit,
    onAnimationsChange: (Boolean) -> Unit,
    onTiltReflectionChange: (Boolean) -> Unit,
    onAutoSelectServerChange: (Boolean) -> Unit,
    onAutoSaveChange: (Boolean) -> Unit,
    onAllowIpLookupChange: (Boolean) -> Unit,
    onStoreIpInHistoryChange: (Boolean) -> Unit,
    onClearHistory: () -> Unit
) {
    val strings = LocalStrings.current
    val scrollState = rememberScrollState()
    var showClearConfirm by remember { mutableStateOf(false) }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            title = { Text(strings.deleteConfirmTitle) },
            text = { Text(strings.deleteConfirmBody) },
            confirmButton = {
                TextButton(onClick = {
                    onClearHistory()
                    showClearConfirm = false
                }) { Text(strings.confirm, color = StatusRed) }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) { Text(strings.cancel) }
            }
        )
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
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )

            // 1. General & Units
            SettingsSection(title = strings.sectionGeneral, tiltOffset = tiltOffset) {
                Text(strings.languageSetting, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = preferences.language == lang,
                            onClick = { onLanguageChange(lang) },
                            label = { Text(lang.displayName) },
                            modifier = Modifier.testTag("lang_chip_${lang.code}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(strings.unitSetting, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.speedUnit == SpeedUnit.MBPS,
                        onClick = { onSpeedUnitChange(SpeedUnit.MBPS) },
                        label = { Text("Mbps") },
                        modifier = Modifier.testTag("unit_mbps")
                    )
                    FilterChip(
                        selected = preferences.speedUnit == SpeedUnit.MB_PER_SEC,
                        onClick = { onSpeedUnitChange(SpeedUnit.MB_PER_SEC) },
                        label = { Text("MB/s") },
                        modifier = Modifier.testTag("unit_mbs")
                    )
                }
            }

            // 2. Appearance & Liquid Glass
            SettingsSection(title = strings.sectionAppearance, tiltOffset = tiltOffset) {
                Text(strings.themeModeSetting, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.DARK,
                        onClick = { onThemeModeChange(ThemeMode.DARK) },
                        label = { Text(strings.themeDark) },
                        modifier = Modifier.testTag("theme_dark")
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.LIGHT,
                        onClick = { onThemeModeChange(ThemeMode.LIGHT) },
                        label = { Text(strings.themeLight) },
                        modifier = Modifier.testTag("theme_light")
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { onThemeModeChange(ThemeMode.SYSTEM) },
                        label = { Text(strings.themeSystem) },
                        modifier = Modifier.testTag("theme_system")
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(strings.accentPaletteSetting, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    AccentPalette.entries.forEach { accent ->
                        val pal = paletteFor(accent)
                        val selected = preferences.accentPalette == accent
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(pal.primary)
                                .border(
                                    width = if (selected) 3.dp else 1.dp,
                                    color = if (selected) Color.White else Color.White.copy(alpha = 0.35f),
                                    shape = CircleShape
                                )
                                .clickable { onAccentPaletteChange(accent) }
                                .testTag("accent_${accent.id}")
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text(strings.gaugeStyleSetting, style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GaugeStyle.entries.forEach { style ->
                        val label = when (style) {
                            GaugeStyle.LIQUID_ARC -> "Liquid Arc"
                            GaugeStyle.NEON_HALO -> "Neon Halo"
                            GaugeStyle.PRECISION_DIAL -> "Precision"
                        }
                        FilterChip(
                            selected = preferences.gaugeStyle == style,
                            onClick = { onGaugeStyleChange(style) },
                            label = { Text(label) }
                        )
                    }
                }

                SettingSwitchRow(
                    title = strings.glassEffectsSetting,
                    checked = preferences.glassEffectsEnabled,
                    onCheckedChange = onGlassEffectsChange
                )
                SettingSwitchRow(
                    title = strings.animationsSetting,
                    checked = preferences.animationsEnabled,
                    onCheckedChange = onAnimationsChange
                )
                SettingSwitchRow(
                    title = strings.tiltReflectionSetting,
                    checked = preferences.tiltReflectionEnabled,
                    onCheckedChange = onTiltReflectionChange
                )
            }

            // 3. Testing & Servers
            SettingsSection(title = strings.sectionTestBehavior, tiltOffset = tiltOffset) {
                SettingSwitchRow(
                    title = strings.autoSelectServerSetting,
                    checked = preferences.autoSelectBestServer,
                    onCheckedChange = onAutoSelectServerChange
                )
                SettingSwitchRow(
                    title = strings.autoSaveSetting,
                    checked = preferences.autoSaveResults,
                    onCheckedChange = onAutoSaveChange
                )
            }

            // 4. Privacy & Data
            SettingsSection(title = strings.sectionPrivacyHistory, tiltOffset = tiltOffset) {
                SettingSwitchRow(
                    title = strings.allowIpLookupSetting,
                    checked = preferences.allowPublicIpLookup,
                    onCheckedChange = onAllowIpLookupChange
                )
                SettingSwitchRow(
                    title = strings.storeIpInHistorySetting,
                    checked = preferences.storeIpInHistory,
                    onCheckedChange = onStoreIpInHistoryChange
                )
                Text(
                    text = strings.privacySummaryNote,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                LiquidGlassButton(
                    onClick = { showClearConfirm = true },
                    accentColor = StatusRed,
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    modifier = Modifier.fillMaxWidth().testTag("settings_clear_history_button")
                ) {
                    Text(strings.clearHistorySetting, color = StatusRed, style = MaterialTheme.typography.labelLarge)
                }
            }

            Spacer(modifier = Modifier.height(116.dp))
        }
    }
}

@Composable
private fun SettingsSection(
    title: String,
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
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = extras.palette.primary
            )
            content()
        }
    }
}

@Composable
private fun SettingSwitchRow(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.weight(1f).padding(end = 12.dp)
        )
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
