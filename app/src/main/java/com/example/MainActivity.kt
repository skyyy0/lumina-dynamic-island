package com.example

import android.Manifest
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.util.SystemPermissionsHelper
import com.example.ui.IslandViewModel
import com.example.ui.components.LiquidGlassBackground
import com.example.ui.components.LiquidGlassNavDock
import com.example.ui.components.LiquidNavItem
import com.example.ui.components.liquidGlass
import com.example.ui.screens.AntiKillShieldScreen
import com.example.ui.screens.CalibrationScreen
import com.example.ui.screens.IslandHomeScreen
import com.example.ui.screens.TriggersScreen
import com.example.ui.theme.LocalGlassPalette
import com.example.ui.theme.LuminaTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            LuminaApp()
        }
    }
}

@Composable
fun LuminaApp(
    viewModel: IslandViewModel = viewModel()
) {
    val context = LocalContext.current
    val config by viewModel.config.collectAsStateWithLifecycle()
    val isServiceRunning by viewModel.isServiceRunning.collectAsStateWithLifecycle()
    val health by viewModel.healthStatus.collectAsStateWithLifecycle()
    val activeMedia by viewModel.activeMedia.collectAsStateWithLifecycle()
    val notificationHistory by viewModel.notificationHistory.collectAsStateWithLifecycle()
    val chargingInfo by viewModel.chargingInfo.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val detectedOemId by viewModel.detectedOemId.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }

    // Refresh real permission health whenever returning from Android System Settings
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshHealthStatus()
    }

    val postNotifLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) {
        viewModel.refreshHealthStatus()
    }

    val navIslandLabel = stringResource(R.string.nav_island)
    val navCalibrateLabel = stringResource(R.string.nav_calibrate)
    val navShieldLabel = stringResource(R.string.nav_shield)
    val navTriggersLabel = stringResource(R.string.nav_triggers)
    val navItems = remember(navIslandLabel, navCalibrateLabel, navShieldLabel, navTriggersLabel) {
        listOf(
            LiquidNavItem("island", navIslandLabel, Icons.Outlined.Layers, Icons.Rounded.Layers, "nav_island"),
            LiquidNavItem("calibrate", navCalibrateLabel, Icons.Outlined.Tune, Icons.Rounded.Tune, "nav_calibrate"),
            LiquidNavItem("shield", navShieldLabel, Icons.Outlined.Shield, Icons.Rounded.Shield, "nav_shield"),
            LiquidNavItem("triggers", navTriggersLabel, Icons.Outlined.AutoAwesome, Icons.Rounded.AutoAwesome, "nav_triggers")
        )
    }

    val handleMasterToggle = {
        viewModel.toggleMasterService {
            SystemPermissionsHelper.openOverlayPermissionSettings(context)
        }
    }

    val handleRequestPostNotif = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            postNotifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            viewModel.refreshHealthStatus()
        }
    }

    LuminaTheme(themePreference = config.themePreference) {
        val g = LocalGlassPalette.current
        LiquidGlassBackground {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useSideRail = maxWidth >= 700.dp

                val screenContent: @Composable (Modifier) -> Unit = { contentMod ->
                    AnimatedContent(
                        targetState = selectedTab,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(200)) + slideInHorizontally(spring(0.88f, 460f)) { it / 14 * dir })
                                .togetherWith(fadeOut(tween(140)) + slideOutHorizontally(tween(140)) { -it / 16 * dir })
                        },
                        modifier = contentMod,
                        label = "tab_content_transition"
                    ) { tab ->
                        when (tab) {
                            0 -> IslandHomeScreen(
                                config = config,
                                isServiceRunning = isServiceRunning,
                                health = health,
                                activeMedia = activeMedia,
                                notificationHistory = notificationHistory,
                                chargingInfo = chargingInfo,
                                timerState = timerState,
                                onToggleService = handleMasterToggle,
                                onNavigateToCalibrate = { selectedTab = 1 },
                                onNavigateToShield = { selectedTab = 2 },
                                onStartTimer = { mins -> viewModel.startTimer(mins) },
                                onToggleTimerPause = { viewModel.toggleTimerPause() },
                                onStopTimer = { viewModel.stopTimer() },
                                onClearNotifications = { viewModel.clearNotificationHistory() },
                                onMediaPlayPause = { viewModel.mediaPlayPause() },
                                onMediaNext = { viewModel.mediaNext() },
                                onMediaPrev = { viewModel.mediaPrev() },
                                onMediaSeekTo = { pos -> viewModel.mediaSeekTo(pos) }
                            )
                            1 -> CalibrationScreen(
                                config = config,
                                isServiceRunning = isServiceRunning,
                                onUpdateConfig = { viewModel.updateConfig(it) },
                                onApplyPreset = { viewModel.applyPreset(it) },
                                onReset = { viewModel.resetCalibration() },
                                onForceOverlayExpand = { viewModel.setCalibrationForceExpand(it) }
                            )
                            2 -> AntiKillShieldScreen(
                                config = config,
                                health = health,
                                detectedOemId = detectedOemId,
                                onUpdateConfig = { viewModel.updateConfig(it) },
                                onToggleService = handleMasterToggle,
                                onRequestPostNotifications = handleRequestPostNotif
                            )
                            else -> TriggersScreen(
                                config = config,
                                onUpdateConfig = { viewModel.updateConfig(it) },
                                onSetTheme = { viewModel.setThemePreference(it) },
                                onSetWaveform = { viewModel.setWaveformStyle(it) }
                            )
                        }
                    }
                }

                if (useSideRail) {
                    Row(modifier = Modifier.fillMaxSize()) {
                        Column(
                            modifier = Modifier
                                .fillMaxHeight()
                                .width(88.dp)
                                .windowInsetsPadding(WindowInsets.statusBars)
                                .padding(horizontal = 8.dp, vertical = 18.dp)
                                .liquidGlass(elevated = true),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            navItems.forEachIndexed { index, item ->
                                NavigationRailItem(
                                    selected = selectedTab == index,
                                    onClick = { selectedTab = index },
                                    icon = {
                                        Icon(
                                            imageVector = if (selectedTab == index) item.selectedIcon else item.icon,
                                            contentDescription = item.label
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = item.label,
                                            style = MaterialTheme.typography.labelMedium
                                        )
                                    },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        unselectedIconColor = g.textSecondary,
                                        unselectedTextColor = g.textSecondary,
                                        indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)
                                    )
                                )
                                if (index < navItems.lastIndex) Spacer(Modifier.height(10.dp))
                            }
                        }
                        screenContent(Modifier.weight(1f).fillMaxHeight())
                    }
                } else {
                    Box(modifier = Modifier.fillMaxSize()) {
                        screenContent(Modifier.fillMaxSize())
                        LiquidGlassNavDock(
                            items = navItems,
                            selectedIndex = selectedTab,
                            onSelect = { selectedTab = it },
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            }
        }
    }
}
