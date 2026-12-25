package com.example.core.model

import android.app.Notification
import android.app.PendingIntent
import android.graphics.Bitmap
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

enum class ThemePreference { SYSTEM, DARK, LIGHT }
enum class WaveformStyle { FLUID_BARS, MINIMAL_DOT, PULSE_RING }

enum class NotificationCategoryType {
    CHAT,
    CALL,
    SOCIAL,
    OTHER
}

@Immutable
data class IslandConfig(
    val offsetXDp: Float = 0f,
    val offsetYDp: Float = 8f,
    val compactWidthDp: Float = 126f,
    val compactHeightDp: Float = 36f,
    val scale: Float = 1.0f,
    val cornerRadiusDp: Float = 24f,
    val expandedWidthScale: Float = 1.0f,
    val glassIntensity: Float = 0.78f,
    val dynamicAccentGlow: Boolean = true,
    val autoCollapseSeconds: Int = 5,
    val hapticFeedback: Boolean = true,
    val tapOpensApp: Boolean = false,
    val swipeToDismiss: Boolean = true,
    val triggerMedia: Boolean = true,
    val triggerNotifications: Boolean = true,
    val triggerCharging: Boolean = true,
    val triggerRingerMode: Boolean = true,
    val triggerTimer: Boolean = true,
    val triggerBluetooth: Boolean = true,
    val triggerVolume: Boolean = true,
    val splitIslandEnabled: Boolean = true,
    val filterChatApps: Boolean = true,
    val filterCalls: Boolean = true,
    val filterSocial: Boolean = true,
    val filterOtherApps: Boolean = true,
    val bootAutoStart: Boolean = true,
    val keepAliveWatchdog: Boolean = true,
    val waveformStyle: WaveformStyle = WaveformStyle.FLUID_BARS,
    val themePreference: ThemePreference = ThemePreference.DARK,
    val wasServiceEnabled: Boolean = false
)

enum class CutoutPreset(
    val id: String,
    val label: String,
    val description: String,
    val offsetXDp: Float,
    val offsetYDp: Float,
    val widthDp: Float,
    val heightDp: Float,
    val cornerRadiusDp: Float,
    val scale: Float
) {
    IPHONE_PRO(
        id = "iphone_pro",
        label = "iPhone Pro",
        description = "126×36 dp · Presisi",
        offsetXDp = 0f,
        offsetYDp = 8f,
        widthDp = 126f,
        heightDp = 36f,
        cornerRadiusDp = 24f,
        scale = 1.0f
    ),
    PUNCH_CENTER(
        id = "punch_center",
        label = "Punch Tengah",
        description = "116×32 dp · Ramping",
        offsetXDp = 0f,
        offsetYDp = 6f,
        widthDp = 116f,
        heightDp = 32f,
        cornerRadiusDp = 20f,
        scale = 1.0f
    ),
    WIDE_PILL(
        id = "wide_pill",
        label = "Dual Cutout",
        description = "168×38 dp · Lebar",
        offsetXDp = 0f,
        offsetYDp = 8f,
        widthDp = 168f,
        heightDp = 38f,
        cornerRadiusDp = 24f,
        scale = 1.0f
    ),
    LEFT_CORNER(
        id = "left_corner",
        label = "Sudut Kiri",
        description = "120×34 dp · X −92",
        offsetXDp = -92f,
        offsetYDp = 6f,
        widthDp = 120f,
        heightDp = 34f,
        cornerRadiusDp = 22f,
        scale = 0.96f
    )
}

@Immutable
data class MediaTrackInfo(
    val packageName: String,
    val appName: String,
    val title: String,
    val artist: String,
    val album: String = "",
    val albumArt: Bitmap? = null,
    val accentColorArgb: Long = 0xFF38BDF8L,
    val durationMs: Long = 0L,
    val positionMs: Long = 0L,
    val isPlaying: Boolean = false,
    val updatedAtMs: Long = System.currentTimeMillis()
) {
    val accentColor: Color get() = Color(accentColorArgb)
}

@Immutable
data class NotificationQuickAction(
    val label: String,
    val actionIntent: PendingIntent?,
    val remoteInputKey: String? = null,
    val rawAction: Notification.Action? = null,
    val isReply: Boolean = false
)

@Immutable
data class IslandNotificationInfo(
    val key: String,
    val packageName: String,
    val appName: String,
    val title: String,
    val text: String,
    val timestampMs: Long,
    val appIcon: Bitmap? = null,
    val senderAvatar: Bitmap? = null,
    val senderName: String? = null,
    val groupName: String? = null,
    val contentIntent: PendingIntent? = null,
    val accentColorArgb: Long = 0xFF60A5FAL,
    val isSensitive: Boolean = false,
    val categoryType: NotificationCategoryType = NotificationCategoryType.OTHER,
    val actions: List<NotificationQuickAction> = emptyList()
) {
    val accentColor: Color get() = Color(accentColorArgb)
    val replyAction: NotificationQuickAction? get() = actions.firstOrNull { it.isReply }
    val displayAvatar: Bitmap? get() = senderAvatar ?: appIcon
}

@Immutable
data class CallAlertInfo(
    val key: String,
    val packageName: String,
    val appName: String,
    val callerName: String,
    val statusText: String,
    val avatar: Bitmap? = null,
    val answerIntent: PendingIntent? = null,
    val declineIntent: PendingIntent? = null,
    val contentIntent: PendingIntent? = null,
    val isOngoing: Boolean = false,
    val startedAtMs: Long = System.currentTimeMillis()
)

@Immutable
data class BluetoothAlertInfo(
    val deviceName: String,
    val connected: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
)

@Immutable
data class VolumeAlertInfo(
    val level: Int,
    val maxLevel: Int,
    val isMuted: Boolean,
    val timestampMs: Long = System.currentTimeMillis()
) {
    val ratio: Float get() = if (maxLevel > 0) (level.toFloat() / maxLevel).coerceIn(0f, 1f) else 0f
}

@Immutable
data class ChargingInfo(
    val percent: Int = 100,
    val isCharging: Boolean = false,
    val isFastCharging: Boolean = false,
    val isPluggedAc: Boolean = false,
    val timestampMs: Long = System.currentTimeMillis()
)

enum class RingerState { NORMAL, VIBRATE, SILENT }

@Immutable
data class TimerState(
    val label: String = "Fokus",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isActive: Boolean = false,
    val endTimestampMs: Long = 0L
)

@Immutable
sealed interface IslandOverlayContent {
    data object Idle : IslandOverlayContent
    data class Media(val track: MediaTrackInfo) : IslandOverlayContent
    data class Notification(val item: IslandNotificationInfo) : IslandOverlayContent
    data class Call(val info: CallAlertInfo) : IslandOverlayContent
    data class Bluetooth(val info: BluetoothAlertInfo) : IslandOverlayContent
    data class Volume(val info: VolumeAlertInfo) : IslandOverlayContent
    data class Charging(val info: ChargingInfo) : IslandOverlayContent
    data class Timer(val timer: TimerState) : IslandOverlayContent
    data class Ringer(val state: RingerState, val timestampMs: Long) : IslandOverlayContent
}

enum class IslandExpansionMode {
    COMPACT,
    EXPANDED
}

@Immutable
data class SystemHealthStatus(
    val canDrawOverlays: Boolean = false,
    val notificationListenerEnabled: Boolean = false,
    val ignoringBatteryOptimizations: Boolean = false,
    val postNotificationsGranted: Boolean = true,
    val serviceRunning: Boolean = false
) {
    val grantedCount: Int
        get() = listOf(
            canDrawOverlays,
            notificationListenerEnabled,
            ignoringBatteryOptimizations,
            postNotificationsGranted,
            serviceRunning
        ).count { it }

    val totalChecks: Int get() = 5
    val scorePercent: Int get() = ((grantedCount.toFloat() / totalChecks) * 100f).toInt()
}
