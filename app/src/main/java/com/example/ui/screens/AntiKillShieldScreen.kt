package com.example.ui.screens

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.OpenInNew
import androidx.compose.material.icons.rounded.PowerSettingsNew
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.IslandConfig
import com.example.core.model.SystemHealthStatus
import com.example.core.util.OemGuide
import com.example.core.util.SystemPermissionsHelper
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.MonoMetricStyle

@Composable
fun AntiKillShieldScreen(
    config: IslandConfig,
    health: SystemHealthStatus,
    detectedOemId: String,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit,
    onToggleService: () -> Unit,
    onRequestPostNotifications: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val g = LocalGlassPalette.current

    val orderedGuides = remember(detectedOemId) {
        val detected = SystemPermissionsHelper.oemGuides.firstOrNull { it.id == detectedOemId }
        val others = SystemPermissionsHelper.oemGuides.filterNot { it.id == detectedOemId }
        listOfNotNull(detected) + others
    }
    var expandedGuideId by remember(detectedOemId) { mutableStateOf<String?>(detectedOemId) }

    val animatedProgress by animateFloatAsState(
        targetValue = health.scorePercent / 100f,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 200f),
        label = "shield_score_arc"
    )
    val scoreColor = when {
        health.scorePercent >= 80 -> EmeraldCharge
        health.scorePercent >= 40 -> AmberTimer
        else -> g.danger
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
            item {
                Column {
                    Text(
                        text = stringResource(R.string.shield_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = g.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.shield_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.textSecondary
                    )
                }
            }

            // Survival Score Ring Card
            item {
                LiquidGlassCard(elevated = true, accentRim = scoreColor, cornerRadius = 30.dp) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(96.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val stroke = 9.dp.toPx()
                                drawArc(
                                    color = if (g.isDark) Color(0x22FFFFFF) else Color(0x160F172A),
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    brush = Brush.sweepGradient(
                                        listOf(scoreColor, g.accentGlow, scoreColor)
                                    ),
                                    startAngle = -90f,
                                    sweepAngle = 360f * animatedProgress,
                                    useCenter = false,
                                    style = Stroke(width = stroke, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                com.example.ui.components.OdometerText(
                                    text = "${health.scorePercent}%",
                                    style = MonoMetricStyle.copy(
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Bold
                                    ),
                                    color = g.textPrimary
                                )
                                Text(
                                    text = "${health.grantedCount}/${health.totalChecks}",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                    color = g.textTertiary
                                )
                            }
                        }

                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = stringResource(R.string.shield_score_label),
                                style = MaterialTheme.typography.labelMedium,
                                color = scoreColor
                            )
                            Text(
                                text = when {
                                    health.scorePercent == 100 -> "Perlindungan Maksimal"
                                    health.scorePercent >= 60 -> "Cukup Stabil — Lengkapi Izin"
                                    else -> "Rentan Dimatikan Sistem"
                                },
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                                color = g.textPrimary
                            )
                            Text(
                                text = "${Build.MANUFACTURER} ${Build.MODEL}",
                                style = MaterialTheme.typography.labelSmall,
                                color = g.textSecondary
                            )
                        }
                    }
                }
            }

            // Real Permission & Protection Checklist
            item {
                Text(
                    text = stringResource(R.string.shield_checklist),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            item {
                LiquidGlassCard(contentPadding = 14.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        ShieldCheckRow(
                            icon = Icons.Rounded.Layers,
                            title = "Tampil di Atas Aplikasi Lain",
                            subtitle = "Wajib agar kapsul Dynamic Island mengambang di sistem.",
                            granted = health.canDrawOverlays,
                            actionLabel = "Izinkan",
                            testTag = "shield_overlay_btn",
                            onClick = { SystemPermissionsHelper.openOverlayPermissionSettings(context) }
                        )
                        ShieldDivider()
                        ShieldCheckRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = "Akses Notifikasi & Media",
                            subtitle = "Membaca notifikasi masuk, Spotify, dan YouTube Music.",
                            granted = health.notificationListenerEnabled,
                            actionLabel = "Aktifkan",
                            testTag = "shield_listener_btn",
                            onClick = { SystemPermissionsHelper.openNotificationListenerSettings(context) }
                        )
                        ShieldDivider()
                        ShieldCheckRow(
                            icon = Icons.Rounded.BatterySaver,
                            title = "Bebas Optimasi Baterai",
                            subtitle = "Mencegah Doze & manajemen memori membunuh overlay.",
                            granted = health.ignoringBatteryOptimizations,
                            actionLabel = "Bebaskan",
                            testTag = "shield_battery_btn",
                            onClick = { SystemPermissionsHelper.requestIgnoreBatteryOptimizations(context) }
                        )
                        ShieldDivider()
                        ShieldCheckRow(
                            icon = Icons.Rounded.Shield,
                            title = "Notifikasi Layanan Latar",
                            subtitle = "Menjaga prioritas Foreground Service tetap tinggi.",
                            granted = health.postNotificationsGranted,
                            actionLabel = "Izinkan",
                            testTag = "shield_post_notif_btn",
                            onClick = onRequestPostNotifications
                        )
                        ShieldDivider()
                        ShieldCheckRow(
                            icon = Icons.Rounded.PowerSettingsNew,
                            title = "Layanan Dynamic Island",
                            subtitle = if (health.serviceRunning) "Berjalan aktif di latar belakang." else "Belum dijalankan.",
                            granted = health.serviceRunning,
                            actionLabel = if (health.serviceRunning) "Aktif" else "Mulai",
                            testTag = "shield_service_btn",
                            onClick = onToggleService
                        )
                    }
                }
            }

            // Persistence Switches
            item {
                Text(
                    text = stringResource(R.string.shield_persistence_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            item {
                LiquidGlassCard(contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Auto-Start Setelah Reboot",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = g.textPrimary
                                )
                                Text(
                                    text = "Nyalakan ulang overlay otomatis saat HP dihidupkan.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = g.textSecondary
                                )
                            }
                            LiquidGlassSwitch(
                                checked = config.bootAutoStart,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(bootAutoStart = v) } },
                                modifier = Modifier.testTag("switch_boot_autostart")
                            )
                        }
                        ShieldDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Penjaga Layanan (Anti-Kill)",
                                    style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                                    color = g.textPrimary
                                )
                                Text(
                                    text = "Jadwalkan pemulihan otomatis saat aplikasi ditutup dari Recent Apps.",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = g.textSecondary
                                )
                            }
                            LiquidGlassSwitch(
                                checked = config.keepAliveWatchdog,
                                onCheckedChange = { v -> onUpdateConfig { it.copy(keepAliveWatchdog = v) } },
                                modifier = Modifier.testTag("switch_watchdog")
                            )
                        }
                    }
                }
            }

            // OEM Manufacturer Guides
            item {
                Text(
                    text = stringResource(R.string.shield_oem_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            items(orderedGuides, key = { it.id }) { guide ->
                OemGuideAccordionCard(
                    guide = guide,
                    isDetected = guide.id == detectedOemId,
                    expanded = expandedGuideId == guide.id,
                    onToggle = {
                        expandedGuideId = if (expandedGuideId == guide.id) null else guide.id
                    },
                    onOpenSettings = {
                        SystemPermissionsHelper.openOemAutoStartOrDetails(context, guide)
                    }
                )
            }
        }
    }
}

@Composable
private fun ShieldDivider() {
    val g = LocalGlassPalette.current
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(g.divider)
    )
}

@Composable
private fun ShieldCheckRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    granted: Boolean,
    actionLabel: String,
    testTag: String,
    onClick: () -> Unit
) {
    val g = LocalGlassPalette.current
    val tint = if (granted) EmeraldCharge else AmberTimer
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(tint.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = tint, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                    color = g.textPrimary
                )
                Icon(
                    imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.WarningAmber,
                    contentDescription = if (granted) "Aktif" else "Perlu izin",
                    tint = tint,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = g.textSecondary
            )
        }
        Spacer(Modifier.width(8.dp))
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .background(
                    if (granted) EmeraldCharge.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                )
                .border(
                    0.8.dp,
                    if (granted) EmeraldCharge.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
                    CircleShape
                )
                .testTag(testTag)
                .clickable(onClick = onClick)
                .padding(horizontal = 13.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = if (granted) "OK" else actionLabel,
                style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
                color = if (granted) EmeraldCharge else MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
private fun OemGuideAccordionCard(
    guide: OemGuide,
    isDetected: Boolean,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val g = LocalGlassPalette.current
    LiquidGlassCard(
        contentPadding = 16.dp,
        accentRim = if (isDetected) g.accentGlow else null
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onToggle),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(modifier = Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Smartphone,
                        contentDescription = guide.brand,
                        tint = if (isDetected) g.accentGlow else g.textSecondary,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = guide.brand,
                                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.5.sp),
                                color = g.textPrimary
                            )
                            if (isDetected) {
                                Text(
                                    text = stringResource(R.string.shield_detected_label),
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = g.accentGlow,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(g.accentGlow.copy(alpha = 0.16f))
                                        .padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                        Text(
                            text = guide.uiName,
                            style = MaterialTheme.typography.labelMedium,
                            color = g.textTertiary
                        )
                    }
                }
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = if (expanded) "Tutup" else "Buka",
                    tint = g.textSecondary
                )
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    guide.steps.forEachIndexed { idx, step ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Text(
                                text = "${idx + 1}",
                                style = MonoMetricStyle.copy(fontSize = 11.sp),
                                color = g.accentGlow,
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(g.accentGlow.copy(alpha = 0.14f))
                                    .padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                            Text(
                                text = step,
                                style = MaterialTheme.typography.bodyMedium,
                                color = g.textSecondary,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                            .border(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f), RoundedCornerShape(14.dp))
                            .clickable(onClick = onOpenSettings),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.OpenInNew,
                            contentDescription = stringResource(R.string.shield_open_settings),
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.shield_open_settings),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}
