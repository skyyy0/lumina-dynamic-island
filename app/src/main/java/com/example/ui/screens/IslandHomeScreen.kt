package com.example.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.BluetoothAlertInfo
import com.example.core.model.CallAlertInfo
import com.example.core.model.ChargingInfo
import com.example.core.model.IslandConfig
import com.example.core.model.IslandExpansionMode
import com.example.core.model.IslandNotificationInfo
import com.example.core.model.IslandOverlayContent
import com.example.core.model.MediaTrackInfo
import com.example.core.model.NotificationCategoryType
import com.example.core.model.NotificationQuickAction
import com.example.core.model.SystemHealthStatus
import com.example.core.model.TimerState
import com.example.core.service.DynamicIslandService
import com.example.core.state.IslandRuntimeBus
import com.example.core.util.SystemPermissionsHelper
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.DynamicIslandPill
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.components.OdometerText
import com.example.ui.components.ShimmerText
import com.example.ui.components.formatMillis
import com.example.ui.components.formatSeconds
import com.example.ui.components.liquidGlass
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMetricStyle
import com.example.ui.theme.RoseAlert
import kotlinx.coroutines.delay

private enum class DemoPreviewMode(val label: String) {
    IDLE("Idle"),
    MUSIC("Musik"),
    DUAL("Dual Split"),
    WHATSAPP("WhatsApp"),
    CALL("Panggilan"),
    BT("Bluetooth"),
    CHARGE("Daya"),
    TIMER("Timer")
}

@Composable
fun IslandHomeScreen(
    config: IslandConfig,
    isServiceRunning: Boolean,
    health: SystemHealthStatus,
    activeMedia: MediaTrackInfo?,
    notificationHistory: List<IslandNotificationInfo>,
    chargingInfo: ChargingInfo,
    timerState: TimerState,
    onToggleService: () -> Unit,
    onNavigateToCalibrate: () -> Unit,
    onNavigateToShield: () -> Unit,
    onStartTimer: (Int) -> Unit,
    onToggleTimerPause: () -> Unit,
    onStopTimer: () -> Unit,
    onClearNotifications: () -> Unit,
    onMediaPlayPause: () -> Unit,
    onMediaNext: () -> Unit,
    onMediaPrev: () -> Unit,
    onMediaSeekTo: (Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val g = LocalGlassPalette.current
    val torchOn by IslandRuntimeBus.torchEnabled.collectAsState()

    var previewMode by remember { mutableStateOf(DemoPreviewMode.DUAL) }
    var previewExpanded by remember { mutableStateOf(false) }
    var demoPlaying by remember { mutableStateOf(true) }
    var demoPositionMs by remember { mutableIntStateOf(78_000) }
    var demoReplySentNote by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(previewMode, demoPlaying) {
        if ((previewMode == DemoPreviewMode.MUSIC || previewMode == DemoPreviewMode.DUAL) && demoPlaying) {
            while (true) {
                delay(1000L)
                demoPositionMs = (demoPositionMs + 1000) % 214_000
            }
        }
    }

    LaunchedEffect(demoReplySentNote) {
        if (demoReplySentNote != null) {
            delay(2200L)
            demoReplySentNote = null
        }
    }

    val demoTrack = MediaTrackInfo(
        packageName = "preview.demo",
        appName = "Simulasi Audio",
        title = "Midnight Glass",
        artist = "Pratinjau Spotify & Media",
        accentColorArgb = 0xFF1DB954L,
        durationMs = 214_000L,
        positionMs = demoPositionMs.toLong(),
        isPlaying = demoPlaying
    )

    val previewPair: Pair<IslandOverlayContent, IslandOverlayContent?> = when (previewMode) {
        DemoPreviewMode.IDLE -> IslandOverlayContent.Idle to null
        DemoPreviewMode.MUSIC -> IslandOverlayContent.Media(demoTrack) to null
        DemoPreviewMode.DUAL -> IslandOverlayContent.Media(demoTrack) to IslandOverlayContent.Timer(
            if (timerState.isActive) timerState
            else TimerState(label = "Fokus", totalSeconds = 300, remainingSeconds = 184, isRunning = true, isActive = true)
        )
        DemoPreviewMode.WHATSAPP -> IslandOverlayContent.Notification(
            IslandNotificationInfo(
                key = "demo_wa",
                packageName = "com.whatsapp",
                appName = "WhatsApp",
                title = "Contoh Pesan · Simulasi",
                text = "Balas langsung dari Dynamic Island tanpa pindah aplikasi.",
                senderName = "Contoh Kontak",
                timestampMs = System.currentTimeMillis(),
                accentColorArgb = 0xFF25D366L,
                categoryType = NotificationCategoryType.CHAT,
                actions = listOf(
                    NotificationQuickAction(label = "Balas", actionIntent = null, remoteInputKey = "reply", isReply = true),
                    NotificationQuickAction(label = "Tandai Dibaca", actionIntent = null, isReply = false)
                )
            )
        ) to null
        DemoPreviewMode.CALL -> IslandOverlayContent.Call(
            CallAlertInfo(
                key = "demo_call",
                packageName = "com.whatsapp",
                appName = "Telepon",
                callerName = "Contoh Panggilan",
                statusText = "Panggilan masuk · Simulasi"
            )
        ) to null
        DemoPreviewMode.BT -> IslandOverlayContent.Bluetooth(
            BluetoothAlertInfo(deviceName = "AirPods / TWS · Simulasi", connected = true)
        ) to null
        DemoPreviewMode.CHARGE -> IslandOverlayContent.Charging(
            chargingInfo.copy(isCharging = true, isFastCharging = true, isPluggedAc = true)
        ) to null
        DemoPreviewMode.TIMER -> IslandOverlayContent.Timer(
            if (timerState.isActive) timerState
            else TimerState(label = "Pratinjau Fokus", totalSeconds = 300, remainingSeconds = 184, isRunning = true, isActive = true)
        ) to null
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .windowInsetsPadding(WindowInsets.statusBars),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 112.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Editorial top header with ReactBits-inspired ShimmerText
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        ShimmerText(
                            text = "Lumina",
                            style = MaterialTheme.typography.displaySmall,
                            baseColor = g.textPrimary,
                            highlightColor = g.accentGlow
                        )
                        Text(
                            text = stringResource(R.string.home_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = g.textSecondary
                        )
                    }
                    StatusBeaconPill(
                        active = isServiceRunning,
                        activeText = "LIVE",
                        idleText = "SIAGA"
                    )
                }
            }

            // Hero Interactive Dynamic Island Stage
            item {
                LiquidGlassCard(
                    elevated = true,
                    cornerRadius = 32.dp,
                    contentPadding = 0.dp,
                    accentRim = if (isServiceRunning) g.positive else g.accentGlow
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 14.dp, bottom = 16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 18.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(R.string.home_preview_label),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    letterSpacing = 1.1.sp,
                                    fontWeight = FontWeight.SemiBold
                                ),
                                color = g.accentGlow
                            )
                            Text(
                                text = demoReplySentNote ?: if (previewExpanded) "Diperluas" else if (previewMode == DemoPreviewMode.DUAL) "Split Dual" else "Ringkas",
                                style = MaterialTheme.typography.labelSmall,
                                color = if (demoReplySentNote != null) EmeraldCharge else g.textTertiary
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp)
                                .height(if (previewExpanded) 204.dp else 112.dp)
                                .clip(RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 20.dp, bottomEnd = 20.dp))
                                .background(
                                    androidx.compose.ui.graphics.Brush.verticalGradient(
                                        if (g.isDark) listOf(Color(0xFF0A1224), Color(0xFF050810))
                                        else listOf(Color(0xFFD5E1F0), Color(0xFFEAF0F7))
                                    )
                                )
                                .border(
                                    width = 1.dp,
                                    color = if (g.isDark) Color(0x28FFFFFF) else Color(0x45FFFFFF),
                                    shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp, bottomStart = 20.dp, bottomEnd = 20.dp)
                                )
                                .padding(top = 12.dp, start = 6.dp, end = 6.dp),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            DynamicIslandPill(
                                config = config,
                                content = previewPair.first,
                                secondaryContent = previewPair.second,
                                expansionMode = if (previewExpanded && previewMode != DemoPreviewMode.IDLE)
                                    IslandExpansionMode.EXPANDED else IslandExpansionMode.COMPACT,
                                maxExpandedWidthDp = 332f,
                                onTap = {
                                    if (previewMode != DemoPreviewMode.IDLE) {
                                        previewExpanded = !previewExpanded
                                    } else {
                                        previewMode = DemoPreviewMode.DUAL
                                        previewExpanded = true
                                    }
                                },
                                onSecondaryTap = { previewExpanded = true },
                                onSwipeUpDismiss = { previewExpanded = false },
                                onPlayPause = { demoPlaying = !demoPlaying },
                                onSkipNext = { demoPositionMs = 0 },
                                onSkipPrevious = { demoPositionMs = 0 },
                                onSeekTo = { demoPositionMs = it.toInt() },
                                onDismissNotification = { previewExpanded = false },
                                onExecuteAction = { demoReplySentNote = "Aksi dijalankan (simulasi)" },
                                onSendReply = { _, msg ->
                                    demoReplySentNote = "Balasan simulasi: \"$msg\""
                                    previewExpanded = false
                                },
                                onDeclineCall = { previewExpanded = false },
                                onAnswerCall = { demoReplySentNote = "Terima panggilan (simulasi)" },
                                onTimerToggle = onToggleTimerPause,
                                onTimerStop = {
                                    if (timerState.isActive) onStopTimer()
                                    else previewExpanded = false
                                }
                            )
                        }

                        Text(
                            text = stringResource(R.string.home_preview_hint),
                            style = MaterialTheme.typography.labelMedium,
                            color = g.textTertiary
                        )

                        Spacer(Modifier.height(12.dp))

                        // Preview mode selector chips
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 14.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            DemoPreviewMode.entries.forEach { mode ->
                                val selected = previewMode == mode
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(
                                            if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            else if (g.isDark) Color(0x14FFFFFF) else Color(0x100F172A)
                                        )
                                        .border(
                                            width = 0.9.dp,
                                            color = if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.72f)
                                            else g.divider,
                                            shape = CircleShape
                                        )
                                        .testTag("preview_chip_${mode.name.lowercase()}")
                                        .clickable {
                                            previewMode = mode
                                            previewExpanded = mode != DemoPreviewMode.IDLE && mode != DemoPreviewMode.DUAL
                                        }
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = mode.label,
                                        style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                                        color = if (selected) MaterialTheme.colorScheme.primary else g.textSecondary
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Master Service Activation Toggle
            item {
                LiquidGlassCard(
                    elevated = true,
                    accentRim = if (isServiceRunning) EmeraldCharge else null,
                    contentPadding = 18.dp
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isServiceRunning) EmeraldCharge.copy(alpha = 0.2f)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        )
                                        .border(
                                            0.9.dp,
                                            if (isServiceRunning) EmeraldCharge.copy(alpha = 0.55f)
                                            else MaterialTheme.colorScheme.primary.copy(alpha = 0.35f),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Layers,
                                        contentDescription = null,
                                        tint = if (isServiceRunning) EmeraldCharge else MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(22.dp)
                                    )
                                }
                                Spacer(Modifier.width(14.dp))
                                Column {
                                    Text(
                                        text = stringResource(
                                            if (isServiceRunning) R.string.home_master_active
                                            else R.string.home_master_inactive
                                        ),
                                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                        color = g.textPrimary
                                    )
                                    Text(
                                        text = if (!health.canDrawOverlays) {
                                            stringResource(R.string.home_overlay_perm_needed)
                                        } else if (isServiceRunning) {
                                            stringResource(R.string.home_master_desc_active)
                                        } else {
                                            stringResource(R.string.home_master_desc_inactive)
                                        },
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = if (!health.canDrawOverlays) g.warning else g.textSecondary
                                    )
                                }
                            }
                            Spacer(Modifier.width(8.dp))
                            LiquidGlassSwitch(
                                checked = isServiceRunning,
                                onCheckedChange = { onToggleService() },
                                accentColor = EmeraldCharge,
                                modifier = Modifier.testTag("master_island_switch")
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            QuickActionGlassPill(
                                icon = Icons.Rounded.Tune,
                                label = "Posisi",
                                modifier = Modifier.weight(1f).testTag("home_goto_calibrate"),
                                onClick = onNavigateToCalibrate
                            )
                            QuickActionGlassPill(
                                icon = Icons.Rounded.Security,
                                label = "Shield ${health.scorePercent}%",
                                accent = if (health.scorePercent == 100) g.positive else g.warning,
                                modifier = Modifier.weight(1f).testTag("home_goto_shield"),
                                onClick = onNavigateToShield
                            )
                            QuickActionGlassPill(
                                icon = if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                                label = if (torchOn) "Nyala" else "Senter",
                                accent = if (torchOn) AmberTimer else g.accentGlow,
                                modifier = Modifier.weight(1f).testTag("home_torch_toggle"),
                                onClick = { DynamicIslandService.toggleTorch(context) }
                            )
                        }
                    }
                }
            }

            // System Health Strip
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    HealthMiniTile(
                        title = "Overlay",
                        ok = health.canDrawOverlays,
                        onClick = { SystemPermissionsHelper.openOverlayPermissionSettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                    HealthMiniTile(
                        title = "Notifikasi",
                        ok = health.notificationListenerEnabled,
                        onClick = { SystemPermissionsHelper.openNotificationListenerSettings(context) },
                        modifier = Modifier.weight(1f)
                    )
                    HealthMiniTile(
                        title = "Baterai",
                        ok = health.ignoringBatteryOptimizations,
                        onClick = { SystemPermissionsHelper.requestIgnoreBatteryOptimizations(context) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Real Built-in Live Activity Timer
            item {
                LiquidGlassCard(accentRim = if (timerState.isActive) AmberTimer else null) {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Timer,
                                    contentDescription = null,
                                    tint = AmberTimer,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.home_timer_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = g.textPrimary
                                )
                            }
                            if (timerState.isActive) {
                                OdometerText(
                                    text = formatSeconds(timerState.remainingSeconds),
                                    style = MonoMetricStyle.copy(fontSize = 18.sp),
                                    color = AmberTimer
                                )
                            }
                        }

                        if (timerState.isActive) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                QuickActionGlassPill(
                                    icon = if (timerState.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    label = if (timerState.isRunning) "Jeda" else "Lanjut",
                                    accent = AmberTimer,
                                    onClick = onToggleTimerPause,
                                    modifier = Modifier.weight(1f)
                                )
                                QuickActionGlassPill(
                                    icon = Icons.Rounded.Stop,
                                    label = "Hentikan",
                                    accent = RoseAlert,
                                    onClick = onStopTimer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        } else {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(1, 5, 15, 25).forEach { mins ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(48.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(if (g.isDark) Color(0x16FFFFFF) else Color(0x100F172A))
                                            .border(0.8.dp, g.divider, RoundedCornerShape(16.dp))
                                            .testTag("quick_timer_${mins}m")
                                            .clickable { onStartTimer(mins) },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = "${mins}m",
                                            style = MonoMetricStyle.copy(fontSize = 13.5.sp),
                                            color = g.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (activeMedia != null) {
                item {
                    RealMediaSessionCard(
                        track = activeMedia,
                        config = config,
                        onPlayPause = onMediaPlayPause,
                        onNext = onMediaNext,
                        onPrev = onMediaPrev,
                        onSeekTo = onMediaSeekTo
                    )
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = stringResource(R.string.home_activity_title),
                        style = MaterialTheme.typography.titleLarge,
                        color = g.textPrimary
                    )
                    if (notificationHistory.isNotEmpty()) {
                        IconButton(onClick = onClearNotifications) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = stringResource(R.string.cd_clear_feed),
                                tint = g.textSecondary
                            )
                        }
                    }
                }
            }

            if (notificationHistory.isEmpty()) {
                item {
                    LiquidGlassCard {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(g.accentGlow.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (health.notificationListenerEnabled)
                                        Icons.Rounded.NotificationsActive else Icons.Rounded.Notifications,
                                    contentDescription = null,
                                    tint = g.accentGlow,
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(Modifier.height(10.dp))
                            Text(
                                text = stringResource(R.string.home_activity_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = g.textPrimary
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Mendukung WhatsApp, Telegram, Instagram, TikTok, Discord, Telepon, Spotify, YouTube Music, Bluetooth, dan lainnya setelah Akses Notifikasi aktif.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = g.textSecondary,
                                textAlign = TextAlign.Center
                            )
                            if (!health.notificationListenerEnabled) {
                                Spacer(Modifier.height(14.dp))
                                Box(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary)
                                        .testTag("grant_notif_listener_btn")
                                        .clickable {
                                            SystemPermissionsHelper.openNotificationListenerSettings(context)
                                        }
                                        .padding(horizontal = 22.dp, vertical = 12.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = stringResource(R.string.home_activity_perm_btn),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                items(notificationHistory, key = { it.key + it.timestampMs }) { item ->
                    NotificationHistoryCard(item = item)
                }
            }
        }
    }
}

@Composable
private fun StatusBeaconPill(
    active: Boolean,
    activeText: String,
    idleText: String
) {
    val g = LocalGlassPalette.current
    val tint by animateColorAsState(
        targetValue = if (active) EmeraldCharge else g.textSecondary,
        animationSpec = spring(stiffness = Spring.StiffnessMedium),
        label = "beacon_tint"
    )
    Row(
        modifier = Modifier
            .liquidGlass(shape = CircleShape, elevated = true)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(tint)
        )
        Text(
            text = if (active) activeText else idleText,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = FontWeight.SemiBold,
                letterSpacing = 0.8.sp
            ),
            color = tint
        )
    }
}

@Composable
private fun QuickActionGlassPill(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    accent: Color = MaterialTheme.colorScheme.primary
) {
    val g = LocalGlassPalette.current
    Row(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(accent.copy(alpha = if (g.isDark) 0.14f else 0.10f))
            .border(0.8.dp, accent.copy(alpha = 0.34f), RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = accent,
            modifier = Modifier.size(16.dp)
        )
        Spacer(Modifier.width(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
            color = g.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun HealthMiniTile(
    title: String,
    ok: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    val tint = if (ok) g.positive else g.warning
    Column(
        modifier = modifier
            .liquidGlass(shape = RoundedCornerShape(20.dp), accentRim = tint)
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = if (ok) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
            contentDescription = title,
            tint = tint,
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = g.textPrimary,
            maxLines = 1
        )
        Text(
            text = if (ok) "Aktif" else "Atur",
            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
            color = tint
        )
    }
}

@Composable
private fun RealMediaSessionCard(
    track: MediaTrackInfo,
    config: IslandConfig,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrev: () -> Unit,
    onSeekTo: (Long) -> Unit
) {
    val g = LocalGlassPalette.current
    LiquidGlassCard(elevated = true, accentRim = track.accentColor) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (track.albumArt != null && !track.albumArt.isRecycled) {
                    Image(
                        bitmap = track.albumArt.asImageBitmap(),
                        contentDescription = track.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(track.accentColor.copy(alpha = 0.25f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MusicNote,
                            contentDescription = track.appName,
                            tint = track.accentColor
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.appName.uppercase(),
                        style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                        color = track.accentColor
                    )
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = g.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = track.artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.textSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                AudioWaveformVisualizer(
                    isPlaying = track.isPlaying,
                    accentColor = track.accentColor,
                    style = config.waveformStyle
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "${formatMillis(track.positionMs)} / ${formatMillis(track.durationMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = g.textTertiary
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrev) {
                        Icon(Icons.Rounded.SkipPrevious, stringResource(R.string.cd_prev_track), tint = g.textPrimary)
                    }
                    IconButton(onClick = onPlayPause) {
                        Icon(
                            if (track.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                            stringResource(R.string.cd_play_pause),
                            tint = track.accentColor
                        )
                    }
                    IconButton(onClick = onNext) {
                        Icon(Icons.Rounded.SkipNext, stringResource(R.string.cd_next_track), tint = g.textPrimary)
                    }
                }
            }
        }
    }
}

@Composable
private fun NotificationHistoryCard(item: IslandNotificationInfo) {
    val g = LocalGlassPalette.current
    val avatar = item.displayAvatar
    LiquidGlassCard(contentPadding = 14.dp, cornerRadius = 22.dp) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (avatar != null && !avatar.isRecycled) {
                Image(
                    bitmap = avatar.asImageBitmap(),
                    contentDescription = item.appName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                )
            } else {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(item.accentColor.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = item.appName,
                        tint = item.accentColor,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.appName,
                    style = MaterialTheme.typography.labelMedium,
                    color = item.accentColor
                )
                Text(
                    text = item.title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = g.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (item.text.isNotEmpty()) {
                    Text(
                        text = if (item.isSensitive) "Konten sensitif disembunyikan" else item.text,
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
