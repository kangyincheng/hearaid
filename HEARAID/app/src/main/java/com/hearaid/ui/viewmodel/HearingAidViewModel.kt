package com.hearaid.ui.viewmodel

import android.app.Application
import android.bluetooth.BluetoothDevice
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.os.IBinder
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.hearaid.accessibility.VoiceFeedback
import com.hearaid.audio.AudioRoute
import com.hearaid.bluetooth.BluetoothController
import com.hearaid.data.SettingsRepository
import com.hearaid.service.HearingAidService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * 主界面状态。
 */
data class HearingAidUiState(
    val isRunning: Boolean = false,
    val bluetoothStatus: String = "蓝牙未连接",
    val connectedDeviceName: String? = null,
    val volume: Float = com.hearaid.data.Defaults.VOLUME,
    val noiseReduction: Float = com.hearaid.data.Defaults.NOISE_REDUCTION,
    val route: AudioRoute = com.hearaid.data.Defaults.ROUTE,
    val voiceFeedback: Boolean = com.hearaid.data.Defaults.VOICE_FEEDBACK,
    val showBluetoothPicker: Boolean = false,
    val hasAudioPermission: Boolean = false,
    val hasBluetoothPermission: Boolean = false,
)

/**
 * 主界面 ViewModel：连接 UI 与 [HearingAidService]，绑定设置持久化与语音报读。
 */
class HearingAidViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = SettingsRepository(app)
    private val bluetooth = BluetoothController(app)
    private val voice = VoiceFeedback.get(app)

    private val _uiState = MutableStateFlow(HearingAidUiState())
    val uiState: StateFlow<HearingAidUiState> = _uiState.asStateFlow()

    private var service: HearingAidService? = null

    private val connection = object : ServiceConnection {
        override fun onServiceConnected(name: ComponentName?, binder: IBinder?) {
            service = (binder as? HearingAidService.LocalBinder)?.service
            // 应用当前参数
            service?.setParams(_uiState.value.volume, _uiState.value.noiseReduction)
            service?.setRoute(_uiState.value.route)
            service?.setHearingProfile(
                com.hearaid.data.Defaults.LOW_GAIN_DB,
                com.hearaid.data.Defaults.MID_GAIN_DB,
                com.hearaid.data.Defaults.HIGH_GAIN_DB,
            )
            service?.startPipeline()
            _uiState.update { it.copy(isRunning = true) }
            refreshBluetoothStatus()
        }

        override fun onServiceDisconnected(name: ComponentName?) {
            service = null
            _uiState.update { it.copy(isRunning = false) }
        }
    }

    init {
        // 加载持久化设置（启动恢复）
        viewModelScope.launch {
            val v = repo.volume.first()
            val n = repo.noiseReduction.first()
            val r = repo.route.first()
            val vf = repo.voiceFeedback.first()
            _uiState.update { it.copy(volume = v, noiseReduction = n, route = r, voiceFeedback = vf) }
            voice.enabled = vf
        }
    }

    fun setPermissions(hasAudio: Boolean, hasBt: Boolean) {
        _uiState.update { it.copy(hasAudioPermission = hasAudio, hasBluetoothPermission = hasBt) }
    }

    fun startHearingAid() {
        val ctx = getApplication<Application>()
        if (!com.hearaid.permission.PermissionHelper.isAudioGranted(ctx)) {
            voice.speak("请先允许录音权限")
            return
        }
        val intent = Intent(ctx, HearingAidService::class.java).apply { action = HearingAidService.ACTION_START }
        ctx.startForegroundService(intent)
        ctx.bindService(Intent(ctx, HearingAidService::class.java), connection, Context.BIND_AUTO_CREATE)
    }

    fun stopHearingAid() {
        service?.stopPipeline()
        try { getApplication<Application>().unbindService(connection) } catch (_: IllegalArgumentException) {}
        val intent = Intent(getApplication(), HearingAidService::class.java).apply { action = HearingAidService.ACTION_STOP }
        getApplication<Application>().startService(intent)
        _uiState.update { it.copy(isRunning = false) }
    }

    fun setVolume(value: Float) {
        _uiState.update { it.copy(volume = value) }
        service?.setParams(value, _uiState.value.noiseReduction)
        viewModelScope.launch { repo.setVolume(value) }
    }

    fun setNoiseReduction(value: Float) {
        _uiState.update { it.copy(noiseReduction = value) }
        service?.setParams(_uiState.value.volume, value)
        viewModelScope.launch { repo.setNoiseReduction(value) }
    }

    fun setRoute(route: AudioRoute) {
        _uiState.update { it.copy(route = route) }
        service?.setRoute(route)
        viewModelScope.launch { repo.setRoute(route) }
    }

    fun setVoiceFeedback(enabled: Boolean) {
        _uiState.update { it.copy(voiceFeedback = enabled) }
        voice.enabled = enabled
        viewModelScope.launch { repo.setVoiceFeedback(enabled) }
    }

    fun openBluetoothPicker() {
        refreshBluetoothStatus()
        _uiState.update { it.copy(showBluetoothPicker = true) }
    }

    fun closeBluetoothPicker() {
        _uiState.update { it.copy(showBluetoothPicker = false) }
    }

    fun bondedDevices(): List<BluetoothDevice> = bluetooth.bondedAudioDevices()

    fun refreshBluetoothStatus() {
        val connected = bluetooth.isHeadsetConnected()
        val status = if (connected) "蓝牙耳机已连接" else "蓝牙未连接"
        _uiState.update { it.copy(bluetoothStatus = status, connectedDeviceName = null) }
    }

    /** UI 按键报读。 */
    fun speak(text: String) = voice.speak(text)

    override fun onCleared() {
        super.onCleared()
        try { getApplication<Application>().unbindService(connection) } catch (_: IllegalArgumentException) {}
    }
}
