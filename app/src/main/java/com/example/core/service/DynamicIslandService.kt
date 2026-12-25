package com.example.core.service

import android.Manifest
import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.PendingIntent
import android.app.RemoteInput
import android.app.Service
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.graphics.PixelFormat
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Build
import android.os.Bundle
import android.os.IBinder
import android.os.SystemClock
import android.view.Gravity
import android.view.HapticFeedbackConstants
import android.view.WindowManager
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.unit.dp
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.example.LuminaApplication
import com.example.MainActivity
import com.example.R
import com.example.core.model.BluetoothAlertInfo
import com.example.core.model.ChargingInfo
import com.example.core.model.IslandExpansionMode
import com.example.core.model.IslandOverlayContent
import com.example.core.model.NotificationQuickAction
import com.example.core.model.RingerState
import com.example.core.model.VolumeAlertInfo
import com.example.core.state.IslandRuntimeBus
import com.example.core.util.SystemPermissionsHelper
import com.example.ui.components.DynamicIslandPill
import com.example.ui.theme.LuminaTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch

/**
 * Foreground Service powering the system-wide Dynamic Island overlay via WindowManager.
 * Handles WhatsApp RemoteInput inline reply (dynamic focus flag toggle), Calls,
 * Bluetooth earbuds connection, Volume HUD, Battery/Charging, Ringer, Timer,
 * Split Dual-Bubble, Torch quick toggle, and Anti Auto-Kill persistence.
 */
class DynamicIslandService : Service() {

    private class OverlayLifecycleOwner :
        LifecycleOwner, SavedStateRegistryOwner, ViewModelStoreOwner {
        private val registry = LifecycleRegistry(this)
        private val savedStateController = SavedStateRegistryController.create(this)
        private val store = ViewModelStore()

        override val lifecycle: Lifecycle get() = registry
        override val savedStateRegistry: SavedStateRegistry get() = savedStateController.savedStateRegistry
        override val viewModelStore: ViewModelStore get() = store

        init {
            savedStateController.performRestore(null)
            registry.currentState = Lifecycle.State.CREATED
            registry.currentState = Lifecycle.State.STARTED
            registry.currentState = Lifecycle.State.RESUMED
        }

        fun destroy() {
            registry.currentState = Lifecycle.State.DESTROYED
            store.clear()
        }
    }

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var windowManager: WindowManager
    private var overlayView: ComposeView? = null
    private var lifecycleOwner: OverlayLifecycleOwner? = null
    private var layoutParams: WindowManager.LayoutParams? = null
    private var autoCollapseJob: Job? = null
    private var volumeDismissJob: Job? = null
    private var btDismissJob: Job? = null
    private var windowShrinkJob: Job? = null
    private var lastIsCharging: Boolean? = null
    private var lastRingerMode: Int? = null
    private var lastMusicVolume: Int? = null
    private var isStoppedByUser = false

    private val systemEventsReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            when (intent?.action) {
                Intent.ACTION_BATTERY_CHANGED -> handleBatteryChanged(intent)
                AudioManager.RINGER_MODE_CHANGED_ACTION -> handleRingerModeChanged()
                BluetoothDevice.ACTION_ACL_CONNECTED -> handleBluetoothEvent(intent, connected = true)
                BluetoothDevice.ACTION_ACL_DISCONNECTED -> handleBluetoothEvent(intent, connected = false)
                "android.media.VOLUME_CHANGED_ACTION" -> handleVolumeChanged()
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        startForegroundSafely()

        if (!SystemPermissionsHelper.canDrawOverlays(this)) {
            stopSelf()
            return
        }

        IslandRuntimeBus.setServiceRunning(true)
        registerSystemReceivers()
        attachOverlayWindow()
        observeWindowBounds()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            isStoppedByUser = true
            serviceScope.launch {
                (application as? LuminaApplication)?.preferences?.setServiceEnabled(false)
            }
            stopSelf()
            return START_NOT_STICKY
        }
        if (overlayView == null && SystemPermissionsHelper.canDrawOverlays(this)) {
            attachOverlayWindow()
        }
        return START_STICKY
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        super.onTaskRemoved(rootIntent)
        val cfg = IslandRuntimeBus.config.value
        if (!isStoppedByUser && cfg.keepAliveWatchdog && cfg.wasServiceEnabled) {
            scheduleRestart()
        }
    }

    override fun onDestroy() {
        autoCollapseJob?.cancel()
        volumeDismissJob?.cancel()
        btDismissJob?.cancel()
        windowShrinkJob?.cancel()
        runCatching { unregisterReceiver(systemEventsReceiver) }
        detachOverlayWindow()
        IslandRuntimeBus.setServiceRunning(false)
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely() {
        val openIntent = PendingIntent.getActivity(
            this,
            100,
            Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this,
            101,
            Intent(this, DynamicIslandService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = NotificationCompat.Builder(this, LuminaApplication.SERVICE_CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(getString(R.string.fgs_notification_title))
            .setContentText(getString(R.string.fgs_notification_text))
            .setContentIntent(openIntent)
            .setOngoing(true)
            .setSilent(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(0, getString(R.string.fgs_action_stop), stopIntent)
            .build()

        val fgsType = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
        } else {
            0
        }
        ServiceCompat.startForeground(
            this,
            LuminaApplication.SERVICE_NOTIFICATION_ID,
            notification,
            fgsType
        )
    }

    private fun registerSystemReceivers() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_BATTERY_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(BluetoothDevice.ACTION_ACL_CONNECTED)
            addAction(BluetoothDevice.ACTION_ACL_DISCONNECTED)
            addAction("android.media.VOLUME_CHANGED_ACTION")
        }
        ContextCompat.registerReceiver(
            this,
            systemEventsReceiver,
            filter,
            ContextCompat.RECEIVER_EXPORTED
        )
    }

    private fun handleBatteryChanged(intent: Intent) {
        val level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
        val scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100).coerceAtLeast(1)
        val pct = if (level >= 0) ((level * 100f) / scale).toInt().coerceIn(0, 100) else 100
        val status = intent.getIntExtra(BatteryManager.EXTRA_STATUS, -1)
        val plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0)
        val isCharging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            (status == BatteryManager.BATTERY_STATUS_FULL && plugged != 0)
        val isAc = plugged == BatteryManager.BATTERY_PLUGGED_AC
        val voltage = intent.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0)
        val isFast = isAc && voltage >= 4300

        val info = ChargingInfo(
            percent = pct,
            isCharging = isCharging,
            isFastCharging = isFast,
            isPluggedAc = isAc
        )
        val switchedToCharging = lastIsCharging == false && isCharging
        lastIsCharging = isCharging
        IslandRuntimeBus.updateCharging(info, triggerAlert = switchedToCharging)
        if (switchedToCharging) {
            scheduleTransientDismiss(4000L) { IslandRuntimeBus.clearChargingAlert() }
        }
    }

    private fun handleRingerModeChanged() {
        val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val mode = audio.ringerMode
        if (lastRingerMode == null) {
            lastRingerMode = mode
            return
        }
        if (lastRingerMode != mode) {
            lastRingerMode = mode
            val ringerState = when (mode) {
                AudioManager.RINGER_MODE_SILENT -> RingerState.SILENT
                AudioManager.RINGER_MODE_VIBRATE -> RingerState.VIBRATE
                else -> RingerState.NORMAL
            }
            IslandRuntimeBus.postRingerAlert(ringerState)
            scheduleTransientDismiss(2400L) { IslandRuntimeBus.clearRingerAlert() }
        }
    }

    @Suppress("DEPRECATION")
    @SuppressLint("MissingPermission")
    private fun handleBluetoothEvent(intent: Intent, connected: Boolean) {
        if (!IslandRuntimeBus.config.value.triggerBluetooth) return
        val canReadName = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(this, Manifest.permission.BLUETOOTH_CONNECT) ==
                PackageManager.PERMISSION_GRANTED
        } else true

        val device: BluetoothDevice? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE, BluetoothDevice::class.java)
        } else {
            intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE)
        }
        val name = if (canReadName) {
            runCatching { device?.name }.getOrNull()?.takeIf { it.isNotBlank() } ?: "Perangkat Bluetooth"
        } else {
            "Audio Bluetooth"
        }

        IslandRuntimeBus.postBluetoothAlert(BluetoothAlertInfo(deviceName = name, connected = connected))
        btDismissJob?.cancel()
        btDismissJob = serviceScope.launch {
            delay(3600L)
            IslandRuntimeBus.clearBluetoothAlert()
            if (!IslandRuntimeBus.forceOverlayExpandedForCalibration.value &&
                IslandRuntimeBus.activeNotification.value == null &&
                IslandRuntimeBus.activeCall.value == null
            ) {
                IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
            }
        }
    }

    private fun handleVolumeChanged() {
        if (!IslandRuntimeBus.config.value.triggerVolume) return
        val audio = getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
        val vol = audio.getStreamVolume(AudioManager.STREAM_MUSIC)
        val max = audio.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        if (lastMusicVolume == null) {
            lastMusicVolume = vol
            return
        }
        if (lastMusicVolume != vol) {
            lastMusicVolume = vol
            IslandRuntimeBus.postVolumeAlert(
                VolumeAlertInfo(level = vol, maxLevel = max, isMuted = vol == 0)
            )
            volumeDismissJob?.cancel()
            volumeDismissJob = serviceScope.launch {
                delay(2000L)
                IslandRuntimeBus.clearVolumeAlert()
            }
        }
    }

    private fun scheduleTransientDismiss(delayMs: Long, action: () -> Unit) {
        serviceScope.launch {
            delay(delayMs)
            action()
            if (!IslandRuntimeBus.forceOverlayExpandedForCalibration.value &&
                IslandRuntimeBus.activeNotification.value == null &&
                IslandRuntimeBus.activeCall.value == null
            ) {
                IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
            }
        }
    }

    private fun sendRemoteInputReply(action: NotificationQuickAction, replyText: String) {
        val raw = action.rawAction
        val pending = action.actionIntent ?: return
        val key = action.remoteInputKey
        if (raw == null || key == null) return
        runCatching {
            val remoteInputs = raw.remoteInputs ?: return
            val fillInIntent = Intent()
            val bundle = Bundle().apply {
                putCharSequence(key, replyText)
            }
            RemoteInput.addResultsToIntent(remoteInputs, fillInIntent, bundle)
            pending.send(applicationContext, 0, fillInIntent)
        }
        IslandRuntimeBus.dismissActiveNotification()
    }

    private fun attachOverlayWindow() {
        if (overlayView != null) return

        val density = resources.displayMetrics.density
        val screenWidthPx = resources.displayMetrics.widthPixels
        val cfg = IslandRuntimeBus.config.value

        val params = WindowManager.LayoutParams(
            ((cfg.compactWidthDp * cfg.scale + 120f) * density).toInt().coerceAtMost(screenWidthPx),
            ((cfg.compactHeightDp * cfg.scale + 44f) * density).toInt(),
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
            x = (cfg.offsetXDp * density).toInt()
            y = (cfg.offsetYDp * density).toInt()
            softInputMode = WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        layoutParams = params

        val owner = OverlayLifecycleOwner()
        lifecycleOwner = owner

        val view = ComposeView(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
            setViewTreeViewModelStoreOwner(owner)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val liveConfig by IslandRuntimeBus.config.collectAsState()
                val expansion by IslandRuntimeBus.expansionMode.collectAsState()
                val replyActive by IslandRuntimeBus.isReplyInputActive.collectAsState()
                val activeMedia by IslandRuntimeBus.activeMedia.collectAsState()
                val activeNotif by IslandRuntimeBus.activeNotification.collectAsState()
                val activeCall by IslandRuntimeBus.activeCall.collectAsState()
                val chargingAlert by IslandRuntimeBus.transientChargingAlert.collectAsState()
                val btAlert by IslandRuntimeBus.transientBluetoothAlert.collectAsState()
                val volAlert by IslandRuntimeBus.transientVolumeAlert.collectAsState()
                val ringerAlert by IslandRuntimeBus.transientRingerAlert.collectAsState()
                val timer by IslandRuntimeBus.timerState.collectAsState()
                val hostView = LocalView.current

                // Observe all sources to re-resolve primary + split dual-bubble secondary live without allocations
                val pair = remember(
                    liveConfig, activeCall, activeNotif, btAlert, chargingAlert,
                    volAlert, ringerAlert, activeMedia, timer
                ) {
                    IslandRuntimeBus.resolvePrimaryAndSecondary()
                }
                val primary = pair.first
                val secondary = pair.second

                // Pause auto-collapse whenever user is typing an inline WhatsApp reply
                LaunchedEffect(activeNotif?.key, expansion, replyActive, liveConfig.autoCollapseSeconds) {
                    autoCollapseJob?.cancel()
                    if (activeNotif != null && !replyActive && liveConfig.autoCollapseSeconds > 0 &&
                        !IslandRuntimeBus.forceOverlayExpandedForCalibration.value
                    ) {
                        autoCollapseJob = launch {
                            delay(liveConfig.autoCollapseSeconds * 1000L)
                            IslandRuntimeBus.dismissActiveNotification()
                        }
                    }
                }

                LuminaTheme(themePreference = liveConfig.themePreference) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = 4.dp),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        DynamicIslandPill(
                            config = liveConfig,
                            content = primary,
                            secondaryContent = secondary,
                            expansionMode = expansion,
                            maxExpandedWidthDp = (resources.displayMetrics.widthPixels / resources.displayMetrics.density) - 18f,
                            onTap = {
                                if (liveConfig.hapticFeedback) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                if (primary is IslandOverlayContent.Idle) {
                                    val openApp = Intent(this@DynamicIslandService, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                                    }
                                    runCatching { startActivity(openApp) }
                                } else if (liveConfig.tapOpensApp && primary is IslandOverlayContent.Media) {
                                    IslandRuntimeBus.onOpenMediaApp?.invoke()
                                } else {
                                    IslandRuntimeBus.setExpansionMode(
                                        if (expansion == IslandExpansionMode.EXPANDED) IslandExpansionMode.COMPACT
                                        else IslandExpansionMode.EXPANDED
                                    )
                                }
                            },
                            onSecondaryTap = {
                                if (liveConfig.hapticFeedback) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
                                }
                                IslandRuntimeBus.setExpansionMode(IslandExpansionMode.EXPANDED)
                            },
                            onLongPress = {
                                if (liveConfig.hapticFeedback) {
                                    hostView.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
                                }
                                if (primary is IslandOverlayContent.Idle) {
                                    toggleTorch(applicationContext)
                                } else {
                                    IslandRuntimeBus.setExpansionMode(
                                        if (expansion == IslandExpansionMode.EXPANDED) IslandExpansionMode.COMPACT
                                        else IslandExpansionMode.EXPANDED
                                    )
                                }
                            },
                            onSwipeUpDismiss = {
                                when (primary) {
                                    is IslandOverlayContent.Notification -> IslandRuntimeBus.dismissActiveNotification()
                                    is IslandOverlayContent.Call -> IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
                                    else -> IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
                                }
                            },
                            onPlayPause = { IslandRuntimeBus.onMediaPlayPause?.invoke() },
                            onSkipNext = { IslandRuntimeBus.onMediaSkipNext?.invoke() },
                            onSkipPrevious = { IslandRuntimeBus.onMediaSkipPrevious?.invoke() },
                            onSeekTo = { ms -> IslandRuntimeBus.onMediaSeekTo?.invoke(ms) },
                            onOpenNotification = { notif ->
                                runCatching { notif.contentIntent?.send() }
                                IslandRuntimeBus.dismissActiveNotification()
                            },
                            onDismissNotification = { IslandRuntimeBus.dismissActiveNotification() },
                            onExecuteAction = { act ->
                                runCatching { act.actionIntent?.send() }
                                IslandRuntimeBus.dismissActiveNotification()
                            },
                            onSendReply = { act, text -> sendRemoteInputReply(act, text) },
                            onReplyModeChanged = { active -> IslandRuntimeBus.setReplyInputActive(active) },
                            onAnswerCall = { call ->
                                runCatching { call.answerIntent?.send() }
                            },
                            onDeclineCall = { call ->
                                runCatching { call.declineIntent?.send() }
                                IslandRuntimeBus.dismissActiveCall()
                            },
                            onOpenCall = { call ->
                                runCatching { call.contentIntent?.send() }
                                IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
                            },
                            onTimerToggle = {
                                val t = IslandRuntimeBus.timerState.value
                                if (t.isActive) {
                                    val now = System.currentTimeMillis()
                                    IslandRuntimeBus.updateTimer(
                                        t.copy(
                                            isRunning = !t.isRunning,
                                            endTimestampMs = if (!t.isRunning) now + t.remainingSeconds * 1000L else t.endTimestampMs
                                        )
                                    )
                                }
                            },
                            onTimerStop = {
                                IslandRuntimeBus.updateTimer(
                                    IslandRuntimeBus.timerState.value.copy(
                                        isActive = false,
                                        isRunning = false,
                                        remainingSeconds = 0
                                    )
                                )
                                IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
                            }
                        )
                    }
                }
            }
        }

        overlayView = view
        runCatching {
            windowManager.addView(view, params)
        }
    }

    private fun observeWindowBounds() {
        serviceScope.launch {
            combine(
                IslandRuntimeBus.config,
                IslandRuntimeBus.expansionMode,
                IslandRuntimeBus.isReplyInputActive,
                IslandRuntimeBus.activeNotification,
                IslandRuntimeBus.activeCall
            ) { cfg, mode, replyActive, _, _ ->
                Triple(cfg, mode, replyActive)
            }.collect { (cfg, mode, replyActive) ->
                val params = layoutParams ?: return@collect
                val view = overlayView ?: return@collect
                val density = resources.displayMetrics.density
                val screenWidthPx = resources.displayMetrics.widthPixels

                val isExpanded = mode == IslandExpansionMode.EXPANDED &&
                    IslandRuntimeBus.resolveCurrentOverlayContent() !is IslandOverlayContent.Idle

                val boxWidthDp = if (isExpanded) {
                    (screenWidthPx / density).coerceAtLeast(360f)
                } else {
                    maxOf(cfg.compactWidthDp + 132f, 268f) * cfg.scale
                }
                val boxHeightDp = if (isExpanded) {
                    if (replyActive) 220f else 210f
                } else {
                    (cfg.compactHeightDp * cfg.scale + 44f)
                }

                val targetW = (boxWidthDp * density).toInt().coerceAtMost(screenWidthPx)
                val targetH = (boxHeightDp * density).toInt()
                val targetX = if (isExpanded) 0 else (cfg.offsetXDp * density).toInt()
                val targetY = (cfg.offsetYDp * density).toInt()

                val baseFlags = WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                    WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS or
                    WindowManager.LayoutParams.FLAG_HARDWARE_ACCELERATED
                val targetFlags = if (replyActive) baseFlags else baseFlags or WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE

                val shrinking = targetW < params.width || targetH < params.height
                if (shrinking && !isExpanded && !replyActive) {
                    // Delay shrinking window bounds so the spring collapse animation is never clipped
                    windowShrinkJob?.cancel()
                    windowShrinkJob = serviceScope.launch {
                        delay(340L)
                        val p = layoutParams ?: return@launch
                        val v = overlayView ?: return@launch
                        if (p.width != targetW || p.height != targetH ||
                            p.x != targetX || p.y != targetY || p.flags != targetFlags
                        ) {
                            p.width = targetW
                            p.height = targetH
                            p.x = targetX
                            p.y = targetY
                            p.flags = targetFlags
                            runCatching { windowManager.updateViewLayout(v, p) }
                        }
                    }
                } else {
                    windowShrinkJob?.cancel()
                    if (params.width != targetW || params.height != targetH ||
                        params.x != targetX || params.y != targetY || params.flags != targetFlags
                    ) {
                        params.width = targetW
                        params.height = targetH
                        params.x = targetX
                        params.y = targetY
                        params.flags = targetFlags
                        runCatching { windowManager.updateViewLayout(view, params) }
                    }
                }
            }
        }
    }

    private fun detachOverlayWindow() {
        overlayView?.let { v ->
            runCatching { windowManager.removeView(v) }
        }
        overlayView = null
        lifecycleOwner?.destroy()
        lifecycleOwner = null
        layoutParams = null
    }

    private fun scheduleRestart() {
        val restartIntent = Intent(applicationContext, DynamicIslandService::class.java)
        val pending = PendingIntent.getService(
            applicationContext,
            202,
            restartIntent,
            PendingIntent.FLAG_ONE_SHOT or PendingIntent.FLAG_IMMUTABLE
        )
        val alarm = getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
        alarm.set(
            AlarmManager.ELAPSED_REALTIME_WAKEUP,
            SystemClock.elapsedRealtime() + 1800L,
            pending
        )
    }

    companion object {
        const val ACTION_STOP = "com.example.action.STOP_ISLAND_SERVICE"

        fun start(context: Context) {
            val intent = Intent(context, DynamicIslandService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            context.stopService(Intent(context, DynamicIslandService::class.java))
        }

        fun toggleTorch(context: Context) {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
            runCatching {
                val cameraId = cm.cameraIdList.firstOrNull() ?: return
                val next = !IslandRuntimeBus.torchEnabled.value
                cm.setTorchMode(cameraId, next)
                IslandRuntimeBus.setTorchEnabled(next)
            }
        }
    }
}
