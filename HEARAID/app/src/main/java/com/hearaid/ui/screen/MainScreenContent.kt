package com.hearaid.ui.screen

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hearaid.audio.AudioRoute
import com.hearaid.ui.viewmodel.HearingAidUiState

/**
 * 主界面具体布局。所有控件均采用大尺寸（大字体/大按钮），方便老年人点击与阅读。
 * 各项设置默认为最佳值，用户可自行调整。
 */
@Composable
fun MainScreenContent(
    state: HearingAidUiState,
    onStart: () -> Unit,
    onStop: () -> Unit,
    onVolumeChange: (Float) -> Unit,
    onNoiseReductionChange: (Float) -> Unit,
    onConnectBluetooth: () -> Unit,
    onRouteToggle: () -> Unit,
    onVoiceFeedbackToggle: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = "HEARAID 听觉助手",
            fontSize = 30.sp,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )

        // 运行状态卡片
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text(
                    text = if (state.isRunning) "● 助听运行中" else "○ 未运行",
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = state.bluetoothStatus,
                    fontSize = 20.sp,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        }

        // 开启/关闭主按钮（最大）
        Button(
            onClick = if (state.isRunning) onStop else onStart,
            modifier = Modifier
                .fillMaxWidth()
                .height(90.dp),
            shape = RoundedCornerShape(16.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (state.isRunning)
                    MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = if (state.isRunning) "关闭助听" else "开启助听",
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // 蓝牙连接按钮
        OutlinedButton(
            onClick = onConnectBluetooth,
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Text(text = "连接蓝牙耳机", fontSize = 22.sp)
        }

        // 音频路由切换（高音质 / 低延迟）
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "声音模式：${state.route.label}",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = state.route.description,
                        fontSize = 16.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = state.route == AudioRoute.SCO, onCheckedChange = { onRouteToggle() })
            }
        }

        // 音量放大滑块
        SettingSlider(
            label = "音量放大",
            value = state.volume,
            onValueChange = onVolumeChange
        )

        // 降噪强度滑块
        SettingSlider(
            label = "降噪强度",
            value = state.noiseReduction,
            onValueChange = onNoiseReductionChange
        )

        // 语音报读开关（无障碍）
        Card(
            modifier = Modifier.fillMaxWidth(),
            elevation = CardDefaults.cardElevation(2.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(text = "语音报读（按键朗读）", fontSize = 20.sp)
                Switch(checked = state.voiceFeedback, onCheckedChange = { onVoiceFeedbackToggle() })
            }
        }
    }
}

@Composable
private fun SettingSlider(
    label: String,
    value: Float,
    onValueChange: (Float) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = "$label：${(value * 100).toInt()}%",
            fontSize = 20.sp,
            fontWeight = FontWeight.Medium
        )
        Slider(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
        )
    }
}
