package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.LuminaApplication
import com.example.core.model.CutoutPreset
import com.example.core.model.IslandConfig
import com.example.core.model.IslandExpansionMode
import com.example.core.model.IslandNotificationInfo
import com.example.core.model.MediaTrackInfo
import com.example.core.model.SystemHealthStatus
import com.example.core.model.ThemePreference
import com.example.core.model.TimerState
import com.example.core.model.WaveformStyle
import com.example.core.service.DynamicIslandService
import com.example.core.state.IslandRuntimeBus
import com.example.core.util.SystemPermissionsHelper
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class IslandViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as LuminaApplication
    private val preferences = app.preferences

    val config: StateFlow<IslandConfig> = IslandRuntimeBus.config
    val isServiceRunning: StateFlow<Boolean> = IslandRuntimeBus.isServiceRunning
    val isListenerConnected: StateFlow<Boolean> = IslandRuntimeBus.isListenerConnected
    val activeMedia: StateFlow<MediaTrackInfo?> = IslandRuntimeBus.activeMedia
    val notificationHistory: StateFlow<List<IslandNotificationInfo>> = IslandRuntimeBus.notificationHistory
    val chargingInfo = IslandRuntimeBus.chargingInfo
    val timerState: StateFlow<TimerState> = IslandRuntimeBus.timerState

    private val _healthStatus = MutableStateFlow(SystemPermissionsHelper.readHealthStatus(app))
    val healthStatus: StateFlow<SystemHealthStatus> = _healthStatus.asStateFlow()

    private val _detectedOemId = MutableStateFlow(SystemPermissionsHelper.detectedManufacturerId())
    val detectedOemId: StateFlow<String> = _detectedOemId.asStateFlow()

    private var saveJob: Job? = null
    private var timerJob: Job? = null

    init {
        viewModelScope.launch {
            val saved = preferences.configFlow.first()
            IslandRuntimeBus.updateConfig(saved)
            refreshHealthStatus()
            if (saved.wasServiceEnabled && SystemPermissionsHelper.canDrawOverlays(app) && !isServiceRunning.value) {
                runCatching { DynamicIslandService.start(app) }
            }
        }
        viewModelScope.launch {
            isServiceRunning.collect {
                refreshHealthStatus()
            }
        }
    }

    fun refreshHealthStatus() {
        _healthStatus.value = SystemPermissionsHelper.readHealthStatus(app)
    }

    fun updateConfig(transform: (IslandConfig) -> IslandConfig) {
        val next = transform(config.value)
        IslandRuntimeBus.updateConfig(next)
        saveJob?.cancel()
        saveJob = viewModelScope.launch {
            delay(180L)
            preferences.saveConfig(next)
        }
    }

    fun applyPreset(preset: CutoutPreset) {
        updateConfig {
            it.copy(
                offsetXDp = preset.offsetXDp,
                offsetYDp = preset.offsetYDp,
                compactWidthDp = preset.widthDp,
                compactHeightDp = preset.heightDp,
                cornerRadiusDp = preset.cornerRadiusDp,
                scale = preset.scale
            )
        }
    }

    fun resetCalibration() {
        applyPreset(CutoutPreset.IPHONE_PRO)
        updateConfig {
            it.copy(expandedWidthScale = 1.0f, glassIntensity = 0.78f, autoCollapseSeconds = 5)
        }
    }

    fun setThemePreference(pref: ThemePreference) {
        updateConfig { it.copy(themePreference = pref) }
    }

    fun setWaveformStyle(style: WaveformStyle) {
        updateConfig { it.copy(waveformStyle = style) }
    }

    fun toggleMasterService(onNeedOverlayPermission: () -> Unit) {
        refreshHealthStatus()
        if (isServiceRunning.value) {
            DynamicIslandService.stop(app)
            viewModelScope.launch { preferences.setServiceEnabled(false) }
            updateConfig { it.copy(wasServiceEnabled = false) }
            return
        }
        if (!SystemPermissionsHelper.canDrawOverlays(app)) {
            onNeedOverlayPermission()
            return
        }
        runCatching {
            DynamicIslandService.start(app)
            viewModelScope.launch { preferences.setServiceEnabled(true) }
            updateConfig { it.copy(wasServiceEnabled = true) }
        }
    }

    fun setCalibrationForceExpand(expanded: Boolean) {
        IslandRuntimeBus.setCalibrationForceExpand(expanded)
    }

    fun clearNotificationHistory() {
        IslandRuntimeBus.clearNotificationHistory()
    }

    fun startTimer(minutes: Int, label: String = "Fokus") {
        val total = (minutes * 60).coerceAtLeast(10)
        val endMs = System.currentTimeMillis() + total * 1000L
        timerJob?.cancel()
        IslandRuntimeBus.updateTimer(
            TimerState(
                label = label,
                totalSeconds = total,
                remainingSeconds = total,
                isRunning = true,
                isActive = true,
                endTimestampMs = endMs
            )
        )
        runTimerLoop()
    }

    fun toggleTimerPause() {
        val current = timerState.value
        if (!current.isActive) return
        val now = System.currentTimeMillis()
        if (current.isRunning) {
            timerJob?.cancel()
            IslandRuntimeBus.updateTimer(current.copy(isRunning = false))
        } else {
            IslandRuntimeBus.updateTimer(
                current.copy(isRunning = true, endTimestampMs = now + current.remainingSeconds * 1000L)
            )
            runTimerLoop()
        }
    }

    fun stopTimer() {
        timerJob?.cancel()
        IslandRuntimeBus.updateTimer(TimerState())
        if (!IslandRuntimeBus.forceOverlayExpandedForCalibration.value) {
            IslandRuntimeBus.setExpansionMode(IslandExpansionMode.COMPACT)
        }
    }

    private fun runTimerLoop() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (true) {
                delay(500L)
                val t = IslandRuntimeBus.timerState.value
                if (!t.isActive || !t.isRunning) break
                val rem = ((t.endTimestampMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                if (rem <= 0) {
                    IslandRuntimeBus.updateTimer(
                        t.copy(remainingSeconds = 0, isRunning = false, isActive = false)
                    )
                    break
                } else if (rem != t.remainingSeconds) {
                    IslandRuntimeBus.updateTimer(t.copy(remainingSeconds = rem))
                }
            }
        }
    }

    fun mediaPlayPause() = IslandRuntimeBus.onMediaPlayPause?.invoke()
    fun mediaNext() = IslandRuntimeBus.onMediaSkipNext?.invoke()
    fun mediaPrev() = IslandRuntimeBus.onMediaSkipPrevious?.invoke()
    fun mediaSeekTo(posMs: Long) = IslandRuntimeBus.onMediaSeekTo?.invoke(posMs)

    override fun onCleared() {
        saveJob?.cancel()
        timerJob?.cancel()
        super.onCleared()
    }
}
