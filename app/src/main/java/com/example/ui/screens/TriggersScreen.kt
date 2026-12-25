package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DynamicFeed
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SwipeUp
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.core.model.IslandConfig
import com.example.core.model.ThemePreference
import com.example.core.model.WaveformStyle
import com.example.ui.components.AudioWaveformVisualizer
import com.example.ui.components.LiquidGlassCard
import com.example.ui.components.LiquidGlassSwitch
import com.example.ui.theme.AmberTimer
import com.example.ui.theme.EmeraldCharge
import com.example.ui.theme.GlacialCyan
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.RoseAlert

@Composable
fun TriggersScreen(
    config: IslandConfig,
    onUpdateConfig: ((IslandConfig) -> IslandConfig) -> Unit,
    onSetTheme: (ThemePreference) -> Unit,
    onSetWaveform: (WaveformStyle) -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    val btPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ ->
        // Even if denied, Bluetooth HUD falls back gracefully to generic "Audio Bluetooth"
    }

    val supportedApps = listOf(
        "WhatsApp" to Color(0xFF25D366),
        "Telegram" to Color(0xFF2AABEE),
        "Spotify" to Color(0xFF1DB954),
        "YT Music" to Color(0xFFFF3B30),
        "Instagram" to Color(0xFFE1306C),
        "Discord" to Color(0xFF5865F2),
        "TikTok" to Color(0xFFFF2D55),
        "Messenger" to Color(0xFF0084FF),
        "LINE" to Color(0xFF06C755)
    )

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
                        text = stringResource(R.string.triggers_title),
                        style = MaterialTheme.typography.headlineMedium,
                        color = g.textPrimary
                    )
                    Text(
                        text = stringResource(R.string.triggers_subtitle),
                        style = MaterialTheme.typography.bodyMedium,
                        color = g.textSecondary
                    )
                }
            }

            // Supported Ecosystem Chips
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Aplikasi Terintegrasi",
                        style = MaterialTheme.typography.titleMedium,
                        color = g.textPrimary
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        supportedApps.forEach { (name, color) ->
                            Row(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = if (g.isDark) 0.14f else 0.10f))
                                    .border(0.8.dp, color.copy(alpha = 0.42f), CircleShape)
                                    .padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(color)
                                )
                                Text(
                                    text = name,
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = g.textPrimary
                                )
                            }
                        }
                    }
                }
            }

            // Event Triggers Section
            item {
                Text(
                    text = stringResource(R.string.triggers_section_events),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            item {
                LiquidGlassCard(contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TriggerRow(
                            icon = Icons.Rounded.DynamicFeed,
                            accent = g.accentGlow,
                            title = "Mode Dual Split Island",
                            subtitle = "Pecah kapsul menjadi 2 gelembung saat Musik + Timer aktif bersamaan.",
                            checked = config.splitIslandEnabled,
                            testTag = "trigger_split",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(splitIslandEnabled = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.MusicNote,
                            accent = Color(0xFF1DB954),
                            title = "Spotify & Pemutar Musik",
                            subtitle = "Sampul album, gelombang audio, progress scrubber & kontrol lagu.",
                            checked = config.triggerMedia,
                            testTag = "trigger_media",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(triggerMedia = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.Notifications,
                            accent = GlacialCyan,
                            title = "Notifikasi Aplikasi",
                            subtitle = "Animasi mekar mulus + tombol balas cepat langsung dari overlay.",
                            checked = config.triggerNotifications,
                            testTag = "trigger_notif",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(triggerNotifications = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.Bluetooth,
                            accent = Color(0xFF38BDF8),
                            title = "Koneksi Bluetooth & TWS",
                            subtitle = "Indikator saat earbuds, headset, atau speaker terhubung.",
                            checked = config.triggerBluetooth,
                            testTag = "trigger_bluetooth",
                            onCheckedChange = { v ->
                                onUpdateConfig { it.copy(triggerBluetooth = v) }
                                if (v && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                    btPermissionLauncher.launch(Manifest.permission.BLUETOOTH_CONNECT)
                                }
                            }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.AutoMirrored.Rounded.VolumeUp,
                            accent = Color(0xFFE2E8F0),
                            title = "HUD Volume Sistem",
                            subtitle = "Tampilkan bilah volume tipis bergaya iOS saat menekan tombol volume.",
                            checked = config.triggerVolume,
                            testTag = "trigger_volume",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(triggerVolume = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.BatteryChargingFull,
                            accent = EmeraldCharge,
                            title = "Pengisian Daya Baterai",
                            subtitle = "Muncul saat charger terhubung beserta status daya cepat.",
                            checked = config.triggerCharging,
                            testTag = "trigger_charging",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(triggerCharging = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.VolumeOff,
                            accent = RoseAlert,
                            title = "Mode Dering / Getar / Senyap",
                            subtitle = "Indikator ringkas saat mode suara perangkat diubah.",
                            checked = config.triggerRingerMode,
                            testTag = "trigger_ringer",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(triggerRingerMode = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.Timer,
                            accent = AmberTimer,
                            title = "Live Activity Timer",
                            subtitle = "Hitung mundur aktif di kapsul sambil membuka aplikasi lain.",
                            checked = config.triggerTimer,
                            testTag = "trigger_timer",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(triggerTimer = v) } }
                        )
                    }
                }
            }

            // App Category Filter Section
            item {
                Text(
                    text = "Filter Kategori Notifikasi",
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            item {
                LiquidGlassCard(contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TriggerRow(
                            icon = Icons.Rounded.Chat,
                            accent = Color(0xFF25D366),
                            title = "WhatsApp & Aplikasi Chat",
                            subtitle = "WhatsApp, Business, Telegram, Messenger, Discord, LINE, SMS.",
                            checked = config.filterChatApps,
                            testTag = "filter_chat",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(filterChatApps = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.Call,
                            accent = EmeraldCharge,
                            title = "Panggilan Masuk & Aktif",
                            subtitle = "Telepon seluler, panggilan WhatsApp, dan VoIP dengan tombol Terima/Tolak.",
                            checked = config.filterCalls,
                            testTag = "filter_calls",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(filterCalls = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.Share,
                            accent = Color(0xFFE1306C),
                            title = "Media Sosial",
                            subtitle = "Instagram, TikTok, X, Facebook, Threads, YouTube.",
                            checked = config.filterSocial,
                            testTag = "filter_social",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(filterSocial = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.Apps,
                            accent = g.textSecondary,
                            title = "Aplikasi Sistem & Lainnya",
                            subtitle = "Email, perbankan, ojek online, marketplace, dan pengingat.",
                            checked = config.filterOtherApps,
                            testTag = "filter_other",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(filterOtherApps = v) } }
                        )
                    }
                }
            }

            // Appearance / Liquid Glass Style
            item {
                Text(
                    text = stringResource(R.string.triggers_section_style),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            item {
                LiquidGlassCard(contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Text(
                            text = stringResource(R.string.triggers_theme_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = g.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ThemeChip(
                                icon = Icons.Rounded.PhoneAndroid,
                                label = "Sistem",
                                selected = config.themePreference == ThemePreference.SYSTEM,
                                onClick = { onSetTheme(ThemePreference.SYSTEM) },
                                modifier = Modifier.weight(1f).testTag("theme_system")
                            )
                            ThemeChip(
                                icon = Icons.Rounded.DarkMode,
                                label = "Obsidian",
                                selected = config.themePreference == ThemePreference.DARK,
                                onClick = { onSetTheme(ThemePreference.DARK) },
                                modifier = Modifier.weight(1f).testTag("theme_dark")
                            )
                            ThemeChip(
                                icon = Icons.Rounded.LightMode,
                                label = "Kristal",
                                selected = config.themePreference == ThemePreference.LIGHT,
                                onClick = { onSetTheme(ThemePreference.LIGHT) },
                                modifier = Modifier.weight(1f).testTag("theme_light")
                            )
                        }

                        TriggerDivider()

                        Text(
                            text = stringResource(R.string.triggers_waveform_label),
                            style = MaterialTheme.typography.bodyLarge.copy(fontWeight = FontWeight.Medium),
                            color = g.textPrimary
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WaveformOptionChip(
                                label = "Gelombang",
                                style = WaveformStyle.FLUID_BARS,
                                selected = config.waveformStyle == WaveformStyle.FLUID_BARS,
                                onClick = { onSetWaveform(WaveformStyle.FLUID_BARS) },
                                modifier = Modifier.weight(1f)
                            )
                            WaveformOptionChip(
                                label = "Titik",
                                style = WaveformStyle.MINIMAL_DOT,
                                selected = config.waveformStyle == WaveformStyle.MINIMAL_DOT,
                                onClick = { onSetWaveform(WaveformStyle.MINIMAL_DOT) },
                                modifier = Modifier.weight(1f)
                            )
                            WaveformOptionChip(
                                label = "Cincin",
                                style = WaveformStyle.PULSE_RING,
                                selected = config.waveformStyle == WaveformStyle.PULSE_RING,
                                onClick = { onSetWaveform(WaveformStyle.PULSE_RING) },
                                modifier = Modifier.weight(1f)
                            )
                        }

                        TriggerDivider()

                        TriggerRow(
                            icon = Icons.Rounded.AutoAwesome,
                            accent = g.accentGlow,
                            title = "Pendaran Warna Dinamis",
                            subtitle = "Tepi Liquid Glass menyerap warna sampul album & aplikasi.",
                            checked = config.dynamicAccentGlow,
                            testTag = "switch_accent_glow",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(dynamicAccentGlow = v) } }
                        )
                    }
                }
            }

            // Gesture & Haptic Behavior
            item {
                Text(
                    text = stringResource(R.string.triggers_section_behavior),
                    style = MaterialTheme.typography.titleMedium,
                    color = g.textPrimary
                )
            }

            item {
                LiquidGlassCard(contentPadding = 16.dp) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        TriggerRow(
                            icon = Icons.Rounded.Vibration,
                            accent = g.accentGlow,
                            title = "Umpan Balik Haptik",
                            subtitle = "Getaran halus setiap kali kapsul disentuh atau diperluas.",
                            checked = config.hapticFeedback,
                            testTag = "switch_haptic",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(hapticFeedback = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.SwipeUp,
                            accent = g.accentGlow,
                            title = "Geser Atas untuk Tutup",
                            subtitle = "Tutup notifikasi atau ringkas kapsul dengan gestur swipe.",
                            checked = config.swipeToDismiss,
                            testTag = "switch_swipe_dismiss",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(swipeToDismiss = v) } }
                        )
                        TriggerDivider()
                        TriggerRow(
                            icon = Icons.Rounded.TouchApp,
                            accent = g.accentGlow,
                            title = "Ketuk Musik Buka Aplikasi",
                            subtitle = "Langsung buka Spotify/player saat kapsul diketuk (tekan lama untuk kontrol).",
                            checked = config.tapOpensApp,
                            testTag = "switch_tap_opens_app",
                            onCheckedChange = { v -> onUpdateConfig { it.copy(tapOpensApp = v) } }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TriggerDivider() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(0.8.dp)
            .background(LocalGlassPalette.current.divider)
    )
}

@Composable
private fun TriggerRow(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    testTag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    val g = LocalGlassPalette.current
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
                .background(accent.copy(alpha = 0.16f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = title, tint = accent, modifier = Modifier.size(19.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 14.sp),
                color = g.textPrimary
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 12.sp),
                color = g.textSecondary
            )
        }
        Spacer(Modifier.width(6.dp))
        LiquidGlassSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = Modifier.testTag(testTag)
        )
    }
}

@Composable
private fun ThemeChip(
    icon: ImageVector,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                else if (g.isDark) Color(0x14FFFFFF) else Color(0x0E0F172A)
            )
            .border(
                0.9.dp,
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else g.divider,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = label,
            tint = if (selected) MaterialTheme.colorScheme.primary else g.textSecondary,
            modifier = Modifier.size(20.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 12.sp),
            color = if (selected) MaterialTheme.colorScheme.primary else g.textSecondary
        )
    }
}

@Composable
private fun WaveformOptionChip(
    label: String,
    style: WaveformStyle,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val g = LocalGlassPalette.current
    val accent = if (selected) MaterialTheme.colorScheme.primary else g.textSecondary
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(18.dp))
            .background(
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.20f)
                else if (g.isDark) Color(0x14FFFFFF) else Color(0x0E0F172A)
            )
            .border(
                0.9.dp,
                if (selected) MaterialTheme.colorScheme.primary.copy(alpha = 0.7f) else g.divider,
                RoundedCornerShape(18.dp)
            )
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Box(modifier = Modifier.height(18.dp), contentAlignment = Alignment.Center) {
            AudioWaveformVisualizer(isPlaying = true, accentColor = accent, style = style)
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontSize = 11.5.sp),
            color = accent
        )
    }
}
