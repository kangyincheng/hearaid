package com.hearaid.ui.screen

import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hearaid.ui.viewmodel.HearingAidViewModel

/**
 * 主界面：大按钮 + 大字体，适合老年人操作；按键时语音报读。
 */
@Composable
fun MainScreen(viewModel: HearingAidViewModel = viewModel()) {
    val uiState by viewModel.uiState.collectAsState()

    if (uiState.showBluetoothPicker) {
        BluetoothPickerDialog(
            devices = viewModel.bondedDevices(),
            onDeviceSelected = { device ->
                viewModel.speak("已选择 ${device.name ?: "蓝牙耳机"}，请在系统设置中连接")
                viewModel.closeBluetoothPicker()
            },
            onDismiss = viewModel::closeBluetoothPicker
        )
    }

    MainScreenContent(
        state = uiState,
        onStart = {
            viewModel.speak(if (uiState.isRunning) "已开启" else "正在开启助听")
            viewModel.startHearingAid()
        },
        onStop = {
            viewModel.speak("已关闭助听")
            viewModel.stopHearingAid()
        },
        onVolumeChange = { viewModel.setVolume(it) },
        onNoiseReductionChange = { viewModel.setNoiseReduction(it) },
        onConnectBluetooth = {
            viewModel.speak("选择蓝牙耳机")
            viewModel.openBluetoothPicker()
        },
        onRouteToggle = {
            val newRoute = if (uiState.route == com.hearaid.audio.AudioRoute.A2DP)
                com.hearaid.audio.AudioRoute.SCO else com.hearaid.audio.AudioRoute.A2DP
            viewModel.speak(newRoute.label)
            viewModel.setRoute(newRoute)
        },
        onVoiceFeedbackToggle = {
            val enabled = !uiState.voiceFeedback
            viewModel.setVoiceFeedback(enabled)
            if (enabled) viewModel.speak("语音报读已开启")
        },
    )
}
