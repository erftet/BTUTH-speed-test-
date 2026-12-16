package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AccentPalette
import com.example.model.AppLanguage
import com.example.model.AppPreferences
import com.example.model.GaugeStyle
import com.example.model.SpeedUnit
import com.example.model.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "btuth_speedtest_prefs")

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val SPEED_UNIT = stringPreferencesKey("speed_unit")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_PALETTE = stringPreferencesKey("accent_palette")
        val GAUGE_STYLE = stringPreferencesKey("gauge_style")
        val GLASS_EFFECTS = booleanPreferencesKey("glass_effects")
        val ANIMATIONS = booleanPreferencesKey("animations")
        val TILT_REFLECTION = booleanPreferencesKey("tilt_reflection")
        val AUTO_SELECT_SERVER = booleanPreferencesKey("auto_select_server")
        val DEFAULT_SERVER_ID = stringPreferencesKey("default_server_id")
        val AUTO_SAVE_RESULTS = booleanPreferencesKey("auto_save_results")
        val ALLOW_PUBLIC_IP_LOOKUP = booleanPreferencesKey("allow_public_ip_lookup")
        val STORE_IP_IN_HISTORY = booleanPreferencesKey("store_ip_in_history")
    }

    val preferences: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            language = prefs[Keys.LANGUAGE]?.let { code ->
                AppLanguage.entries.find { it.code == code }
            } ?: AppLanguage.ENGLISH,
            speedUnit = prefs[Keys.SPEED_UNIT]?.let { id ->
                SpeedUnit.entries.find { it.id == id }
            } ?: SpeedUnit.MBPS,
            themeMode = prefs[Keys.THEME_MODE]?.let { name ->
                runCatching { ThemeMode.valueOf(name) }.getOrNull()
            } ?: ThemeMode.DARK,
            accentPalette = prefs[Keys.ACCENT_PALETTE]?.let { id ->
                AccentPalette.entries.find { it.id == id }
            } ?: AccentPalette.AQUA_SAPPHIRE,
            gaugeStyle = prefs[Keys.GAUGE_STYLE]?.let { id ->
                GaugeStyle.entries.find { it.id == id }
            } ?: GaugeStyle.LIQUID_ARC,
            glassEffectsEnabled = prefs[Keys.GLASS_EFFECTS] ?: true,
            animationsEnabled = prefs[Keys.ANIMATIONS] ?: true,
            tiltReflectionEnabled = prefs[Keys.TILT_REFLECTION] ?: true,
            autoSelectBestServer = prefs[Keys.AUTO_SELECT_SERVER] ?: true,
            defaultServerId = prefs[Keys.DEFAULT_SERVER_ID] ?: "cf-global",
            autoSaveResults = prefs[Keys.AUTO_SAVE_RESULTS] ?: true,
            allowPublicIpLookup = prefs[Keys.ALLOW_PUBLIC_IP_LOOKUP] ?: true,
            storeIpInHistory = prefs[Keys.STORE_IP_IN_HISTORY] ?: false
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.dataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setSpeedUnit(unit: SpeedUnit) {
        context.dataStore.edit { it[Keys.SPEED_UNIT] = unit.id }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentPalette(palette: AccentPalette) {
        context.dataStore.edit { it[Keys.ACCENT_PALETTE] = palette.id }
    }

    suspend fun setGaugeStyle(style: GaugeStyle) {
        context.dataStore.edit { it[Keys.GAUGE_STYLE] = style.id }
    }

    suspend fun setGlassEffectsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GLASS_EFFECTS] = enabled }
    }

    suspend fun setAnimationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ANIMATIONS] = enabled }
    }

    suspend fun setTiltReflectionEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.TILT_REFLECTION] = enabled }
    }

    suspend fun setAutoSelectBestServer(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SELECT_SERVER] = enabled }
    }

    suspend fun setDefaultServerId(serverId: String) {
        context.dataStore.edit { it[Keys.DEFAULT_SERVER_ID] = serverId }
    }

    suspend fun setAutoSaveResults(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SAVE_RESULTS] = enabled }
    }

    suspend fun setAllowPublicIpLookup(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ALLOW_PUBLIC_IP_LOOKUP] = enabled }
    }

    suspend fun setStoreIpInHistory(enabled: Boolean) {
        context.dataStore.edit { it[Keys.STORE_IP_IN_HISTORY] = enabled }
    }
}
