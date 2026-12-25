package com.example.core.state

import com.example.core.model.BluetoothAlertInfo
import com.example.core.model.CallAlertInfo
import com.example.core.model.ChargingInfo
import com.example.core.model.IslandConfig
import com.example.core.model.IslandExpansionMode
import com.example.core.model.IslandNotificationInfo
import com.example.core.model.IslandOverlayContent
import com.example.core.model.MediaTrackInfo
import com.example.core.model.NotificationCategoryType
import com.example.core.model.RingerState
import com.example.core.model.TimerState
import com.example.core.model.VolumeAlertInfo
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update

/**
 * In-process real-time state bus bridging MainActivity, ViewModel,
 * DynamicIslandService (WindowManager overlay), and IslandNotificationListener.
 */
object IslandRuntimeBus {

    private val _config = MutableStateFlow(IslandConfig())
    val config: StateFlow<IslandConfig> = _config.asStateFlow()

    private val _isServiceRunning = MutableStateFlow(false)
    val isServiceRunning: StateFlow<Boolean> = _isServiceRunning.asStateFlow()

    private val _isListenerConnected = MutableStateFlow(false)
    val isListenerConnected: StateFlow<Boolean> = _isListenerConnected.asStateFlow()

    private val _expansionMode = MutableStateFlow(IslandExpansionMode.COMPACT)
    val expansionMode: StateFlow<IslandExpansionMode> = _expansionMode.asStateFlow()

    private val _isReplyInputActive = MutableStateFlow(false)
    val isReplyInputActive: StateFlow<Boolean> = _isReplyInputActive.asStateFlow()

    private val _forceOverlayExpandedForCalibration = MutableStateFlow(false)
    val forceOverlayExpandedForCalibration: StateFlow<Boolean> = _forceOverlayExpandedForCalibration.asStateFlow()

    private val _activeMedia = MutableStateFlow<MediaTrackInfo?>(null)
    val activeMedia: StateFlow<MediaTrackInfo?> = _activeMedia.asStateFlow()

    private val _activeNotification = MutableStateFlow<IslandNotificationInfo?>(null)
    val activeNotification: StateFlow<IslandNotificationInfo?> = _activeNotification.asStateFlow()

    private val _activeCall = MutableStateFlow<CallAlertInfo?>(null)
    val activeCall: StateFlow<CallAlertInfo?> = _activeCall.asStateFlow()

    private val _notificationHistory = MutableStateFlow<List<IslandNotificationInfo>>(emptyList())
    val notificationHistory: StateFlow<List<IslandNotificationInfo>> = _notificationHistory.asStateFlow()

    private val _chargingInfo = MutableStateFlow(ChargingInfo())
    val chargingInfo: StateFlow<ChargingInfo> = _chargingInfo.asStateFlow()

    private val _transientChargingAlert = MutableStateFlow<ChargingInfo?>(null)
    val transientChargingAlert: StateFlow<ChargingInfo?> = _transientChargingAlert.asStateFlow()

    private val _transientBluetoothAlert = MutableStateFlow<BluetoothAlertInfo?>(null)
    val transientBluetoothAlert: StateFlow<BluetoothAlertInfo?> = _transientBluetoothAlert.asStateFlow()

    private val _transientVolumeAlert = MutableStateFlow<VolumeAlertInfo?>(null)
    val transientVolumeAlert: StateFlow<VolumeAlertInfo?> = _transientVolumeAlert.asStateFlow()

    private val _transientRingerAlert = MutableStateFlow<Pair<RingerState, Long>?>(null)
    val transientRingerAlert: StateFlow<Pair<RingerState, Long>?> = _transientRingerAlert.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _torchEnabled = MutableStateFlow(false)
    val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

    // Transport action callbacks registered by IslandNotificationListener / MediaSessionTracker
    @Volatile var onMediaPlayPause: (() -> Unit)? = null
    @Volatile var onMediaSkipNext: (() -> Unit)? = null
    @Volatile var onMediaSkipPrevious: (() -> Unit)? = null
    @Volatile var onMediaSeekTo: ((Long) -> Unit)? = null
    @Volatile var onOpenMediaApp: (() -> Unit)? = null

    fun updateConfig(newConfig: IslandConfig) {
        _config.value = newConfig
    }

    fun setServiceRunning(running: Boolean) {
        _isServiceRunning.value = running
        if (!running) {
            _expansionMode.value = IslandExpansionMode.COMPACT
            _isReplyInputActive.value = false
        }
    }

    fun setListenerConnected(connected: Boolean) {
        _isListenerConnected.value = connected
    }

    fun setExpansionMode(mode: IslandExpansionMode) {
        _expansionMode.value = mode
        if (mode == IslandExpansionMode.COMPACT) {
            _isReplyInputActive.value = false
        }
    }

    fun setReplyInputActive(active: Boolean) {
        _isReplyInputActive.value = active
        if (active) {
            _expansionMode.value = IslandExpansionMode.EXPANDED
        }
    }

    fun setCalibrationForceExpand(force: Boolean) {
        _forceOverlayExpandedForCalibration.value = force
        _expansionMode.value = if (force) IslandExpansionMode.EXPANDED else IslandExpansionMode.COMPACT
    }

    fun updateMedia(track: MediaTrackInfo?) {
        _activeMedia.value = track
    }

    fun postCall(call: CallAlertInfo) {
        if (!_config.value.filterCalls) return
        _activeCall.value = call
        _expansionMode.value = IslandExpansionMode.EXPANDED
    }

    fun removeCallByKey(key: String) {
        if (_activeCall.value?.key == key) {
            _activeCall.value = null
            if (!_forceOverlayExpandedForCalibration.value) {
                _expansionMode.value = IslandExpansionMode.COMPACT
            }
        }
    }

    fun dismissActiveCall() {
        _activeCall.value = null
        if (!_forceOverlayExpandedForCalibration.value) {
            _expansionMode.value = IslandExpansionMode.COMPACT
        }
    }

    fun postNotification(info: IslandNotificationInfo) {
        val cfg = _config.value
        val categoryAllowed = when (info.categoryType) {
            NotificationCategoryType.CHAT -> cfg.filterChatApps
            NotificationCategoryType.CALL -> cfg.filterCalls
            NotificationCategoryType.SOCIAL -> cfg.filterSocial
            NotificationCategoryType.OTHER -> cfg.filterOtherApps
        }
        _notificationHistory.update { existing ->
            (listOf(info) + existing.filterNot { it.key == info.key }).take(30)
        }
        if (cfg.triggerNotifications && categoryAllowed) {
            _activeNotification.value = info
            _isReplyInputActive.value = false
            _expansionMode.value = IslandExpansionMode.EXPANDED
        }
    }

    fun dismissActiveNotification() {
        _activeNotification.value = null
        _isReplyInputActive.value = false
        if (!_forceOverlayExpandedForCalibration.value) {
            _expansionMode.value = IslandExpansionMode.COMPACT
        }
    }

    fun removeNotificationByKey(key: String) {
        if (_activeNotification.value?.key == key) {
            dismissActiveNotification()
        }
        removeCallByKey(key)
    }

    fun clearNotificationHistory() {
        _notificationHistory.value = emptyList()
    }

    fun updateCharging(info: ChargingInfo, triggerAlert: Boolean) {
        _chargingInfo.value = info
        if (triggerAlert && _config.value.triggerCharging) {
            _transientChargingAlert.value = info
            _expansionMode.value = IslandExpansionMode.EXPANDED
        }
    }

    fun clearChargingAlert() {
        _transientChargingAlert.value = null
    }

    fun postBluetoothAlert(info: BluetoothAlertInfo) {
        if (_config.value.triggerBluetooth) {
            _transientBluetoothAlert.value = info
            _expansionMode.value = IslandExpansionMode.EXPANDED
        }
    }

    fun clearBluetoothAlert() {
        _transientBluetoothAlert.value = null
    }

    fun postVolumeAlert(info: VolumeAlertInfo) {
        if (_config.value.triggerVolume) {
            _transientVolumeAlert.value = info
            _expansionMode.value = IslandExpansionMode.COMPACT
        }
    }

    fun clearVolumeAlert() {
        _transientVolumeAlert.value = null
    }

    fun postRingerAlert(state: RingerState) {
        if (_config.value.triggerRingerMode) {
            _transientRingerAlert.value = state to System.currentTimeMillis()
            _expansionMode.value = IslandExpansionMode.COMPACT
        }
    }

    fun clearRingerAlert() {
        _transientRingerAlert.value = null
    }

    fun updateTimer(timer: TimerState) {
        _timerState.value = timer
    }

    fun setTorchEnabled(enabled: Boolean) {
        _torchEnabled.value = enabled
    }

    fun resolvePrimaryAndSecondary(): Pair<IslandOverlayContent, IslandOverlayContent?> {
        val cfg = _config.value
        val activeSources = mutableListOf<IslandOverlayContent>()

        _activeCall.value?.let { if (cfg.filterCalls) activeSources.add(IslandOverlayContent.Call(it)) }
        _activeNotification.value?.let { if (cfg.triggerNotifications) activeSources.add(IslandOverlayContent.Notification(it)) }
        _transientBluetoothAlert.value?.let { if (cfg.triggerBluetooth) activeSources.add(IslandOverlayContent.Bluetooth(it)) }
        _transientChargingAlert.value?.let { if (cfg.triggerCharging) activeSources.add(IslandOverlayContent.Charging(it)) }
        _transientVolumeAlert.value?.let { if (cfg.triggerVolume) activeSources.add(IslandOverlayContent.Volume(it)) }
        _transientRingerAlert.value?.let { if (cfg.triggerRingerMode) activeSources.add(IslandOverlayContent.Ringer(it.first, it.second)) }

        val media = _activeMedia.value
        if (cfg.triggerMedia && media != null && media.isPlaying) {
            activeSources.add(IslandOverlayContent.Media(media))
        }
        val timer = _timerState.value
        if (cfg.triggerTimer && timer.isActive) {
            activeSources.add(IslandOverlayContent.Timer(timer))
        }
        if (cfg.triggerMedia && media != null && !media.isPlaying) {
            activeSources.add(IslandOverlayContent.Media(media))
        }

        val primary = activeSources.firstOrNull() ?: return IslandOverlayContent.Idle to null
        val secondary = if (cfg.splitIslandEnabled) {
            // Iconic iOS dual-bubble appears when primary is compact-eligible alongside Timer or Media
            activeSources.drop(1).firstOrNull {
                it is IslandOverlayContent.Timer || it is IslandOverlayContent.Media
            }
        } else {
            null
        }
        return primary to secondary
    }

    fun resolveCurrentOverlayContent(): IslandOverlayContent = resolvePrimaryAndSecondary().first
}
