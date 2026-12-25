package com.example.core.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.core.model.CutoutPreset
import com.example.core.model.IslandConfig
import com.example.core.model.ThemePreference
import com.example.core.model.WaveformStyle
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.islandDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "lumina_island_prefs"
)

class IslandPreferences(private val context: Context) {

    private object Keys {
        val OFFSET_X = floatPreferencesKey("offset_x_dp")
        val OFFSET_Y = floatPreferencesKey("offset_y_dp")
        val COMPACT_WIDTH = floatPreferencesKey("compact_width_dp")
        val COMPACT_HEIGHT = floatPreferencesKey("compact_height_dp")
        val SCALE = floatPreferencesKey("scale")
        val CORNER_RADIUS = floatPreferencesKey("corner_radius_dp")
        val EXPANDED_WIDTH_SCALE = floatPreferencesKey("expanded_width_scale")
        val GLASS_INTENSITY = floatPreferencesKey("glass_intensity")
        val DYNAMIC_ACCENT_GLOW = booleanPreferencesKey("dynamic_accent_glow")
        val AUTO_COLLAPSE_SECONDS = intPreferencesKey("auto_collapse_seconds")
        val HAPTIC_FEEDBACK = booleanPreferencesKey("haptic_feedback")
        val TAP_OPENS_APP = booleanPreferencesKey("tap_opens_app")
        val SWIPE_TO_DISMISS = booleanPreferencesKey("swipe_to_dismiss")
        val TRIGGER_MEDIA = booleanPreferencesKey("trigger_media")
        val TRIGGER_NOTIFICATIONS = booleanPreferencesKey("trigger_notifications")
        val TRIGGER_CHARGING = booleanPreferencesKey("trigger_charging")
        val TRIGGER_RINGER = booleanPreferencesKey("trigger_ringer")
        val TRIGGER_TIMER = booleanPreferencesKey("trigger_timer")
        val TRIGGER_BLUETOOTH = booleanPreferencesKey("trigger_bluetooth")
        val TRIGGER_VOLUME = booleanPreferencesKey("trigger_volume")
        val SPLIT_ISLAND = booleanPreferencesKey("split_island_enabled")
        val FILTER_CHAT = booleanPreferencesKey("filter_chat_apps")
        val FILTER_CALLS = booleanPreferencesKey("filter_calls")
        val FILTER_SOCIAL = booleanPreferencesKey("filter_social")
        val FILTER_OTHER = booleanPreferencesKey("filter_other_apps")
        val BOOT_AUTO_START = booleanPreferencesKey("boot_auto_start")
        val KEEP_ALIVE_WATCHDOG = booleanPreferencesKey("keep_alive_watchdog")
        val WAVEFORM_STYLE = stringPreferencesKey("waveform_style")
        val THEME_PREFERENCE = stringPreferencesKey("theme_preference")
        val WAS_SERVICE_ENABLED = booleanPreferencesKey("was_service_enabled")
    }

    val configFlow: Flow<IslandConfig> = context.islandDataStore.data
        .catch { err ->
            if (err is IOException) emit(emptyPreferences()) else throw err
        }
        .map { p ->
            IslandConfig(
                offsetXDp = p[Keys.OFFSET_X] ?: 0f,
                offsetYDp = p[Keys.OFFSET_Y] ?: 8f,
                compactWidthDp = p[Keys.COMPACT_WIDTH] ?: 126f,
                compactHeightDp = p[Keys.COMPACT_HEIGHT] ?: 36f,
                scale = p[Keys.SCALE] ?: 1.0f,
                cornerRadiusDp = p[Keys.CORNER_RADIUS] ?: 24f,
                expandedWidthScale = p[Keys.EXPANDED_WIDTH_SCALE] ?: 1.0f,
                glassIntensity = p[Keys.GLASS_INTENSITY] ?: 0.78f,
                dynamicAccentGlow = p[Keys.DYNAMIC_ACCENT_GLOW] ?: true,
                autoCollapseSeconds = p[Keys.AUTO_COLLAPSE_SECONDS] ?: 5,
                hapticFeedback = p[Keys.HAPTIC_FEEDBACK] ?: true,
                tapOpensApp = p[Keys.TAP_OPENS_APP] ?: false,
                swipeToDismiss = p[Keys.SWIPE_TO_DISMISS] ?: true,
                triggerMedia = p[Keys.TRIGGER_MEDIA] ?: true,
                triggerNotifications = p[Keys.TRIGGER_NOTIFICATIONS] ?: true,
                triggerCharging = p[Keys.TRIGGER_CHARGING] ?: true,
                triggerRingerMode = p[Keys.TRIGGER_RINGER] ?: true,
                triggerTimer = p[Keys.TRIGGER_TIMER] ?: true,
                triggerBluetooth = p[Keys.TRIGGER_BLUETOOTH] ?: true,
                triggerVolume = p[Keys.TRIGGER_VOLUME] ?: true,
                splitIslandEnabled = p[Keys.SPLIT_ISLAND] ?: true,
                filterChatApps = p[Keys.FILTER_CHAT] ?: true,
                filterCalls = p[Keys.FILTER_CALLS] ?: true,
                filterSocial = p[Keys.FILTER_SOCIAL] ?: true,
                filterOtherApps = p[Keys.FILTER_OTHER] ?: true,
                bootAutoStart = p[Keys.BOOT_AUTO_START] ?: true,
                keepAliveWatchdog = p[Keys.KEEP_ALIVE_WATCHDOG] ?: true,
                waveformStyle = p[Keys.WAVEFORM_STYLE]
                    ?.let { raw -> runCatching { WaveformStyle.valueOf(raw) }.getOrNull() }
                    ?: WaveformStyle.FLUID_BARS,
                themePreference = p[Keys.THEME_PREFERENCE]
                    ?.let { raw -> runCatching { ThemePreference.valueOf(raw) }.getOrNull() }
                    ?: ThemePreference.DARK,
                wasServiceEnabled = p[Keys.WAS_SERVICE_ENABLED] ?: false
            )
        }

    suspend fun saveConfig(config: IslandConfig) {
        context.islandDataStore.edit { p ->
            p[Keys.OFFSET_X] = config.offsetXDp.coerceIn(-140f, 140f)
            p[Keys.OFFSET_Y] = config.offsetYDp.coerceIn(-16f, 140f)
            p[Keys.COMPACT_WIDTH] = config.compactWidthDp.coerceIn(72f, 240f)
            p[Keys.COMPACT_HEIGHT] = config.compactHeightDp.coerceIn(24f, 56f)
            p[Keys.SCALE] = config.scale.coerceIn(0.75f, 1.45f)
            p[Keys.CORNER_RADIUS] = config.cornerRadiusDp.coerceIn(10f, 34f)
            p[Keys.EXPANDED_WIDTH_SCALE] = config.expandedWidthScale.coerceIn(0.82f, 1.15f)
            p[Keys.GLASS_INTENSITY] = config.glassIntensity.coerceIn(0.25f, 1.0f)
            p[Keys.DYNAMIC_ACCENT_GLOW] = config.dynamicAccentGlow
            p[Keys.AUTO_COLLAPSE_SECONDS] = config.autoCollapseSeconds
            p[Keys.HAPTIC_FEEDBACK] = config.hapticFeedback
            p[Keys.TAP_OPENS_APP] = config.tapOpensApp
            p[Keys.SWIPE_TO_DISMISS] = config.swipeToDismiss
            p[Keys.TRIGGER_MEDIA] = config.triggerMedia
            p[Keys.TRIGGER_NOTIFICATIONS] = config.triggerNotifications
            p[Keys.TRIGGER_CHARGING] = config.triggerCharging
            p[Keys.TRIGGER_RINGER] = config.triggerRingerMode
            p[Keys.TRIGGER_TIMER] = config.triggerTimer
            p[Keys.TRIGGER_BLUETOOTH] = config.triggerBluetooth
            p[Keys.TRIGGER_VOLUME] = config.triggerVolume
            p[Keys.SPLIT_ISLAND] = config.splitIslandEnabled
            p[Keys.FILTER_CHAT] = config.filterChatApps
            p[Keys.FILTER_CALLS] = config.filterCalls
            p[Keys.FILTER_SOCIAL] = config.filterSocial
            p[Keys.FILTER_OTHER] = config.filterOtherApps
            p[Keys.BOOT_AUTO_START] = config.bootAutoStart
            p[Keys.KEEP_ALIVE_WATCHDOG] = config.keepAliveWatchdog
            p[Keys.WAVEFORM_STYLE] = config.waveformStyle.name
            p[Keys.THEME_PREFERENCE] = config.themePreference.name
            p[Keys.WAS_SERVICE_ENABLED] = config.wasServiceEnabled
        }
    }

    suspend fun setServiceEnabled(enabled: Boolean) {
        context.islandDataStore.edit { p ->
            p[Keys.WAS_SERVICE_ENABLED] = enabled
        }
    }

    suspend fun applyPreset(preset: CutoutPreset, current: IslandConfig) {
        saveConfig(
            current.copy(
                offsetXDp = preset.offsetXDp,
                offsetYDp = preset.offsetYDp,
                compactWidthDp = preset.widthDp,
                compactHeightDp = preset.heightDp,
                cornerRadiusDp = preset.cornerRadiusDp,
                scale = preset.scale
            )
        )
    }
}
