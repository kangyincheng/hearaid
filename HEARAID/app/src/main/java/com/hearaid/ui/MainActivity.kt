package com.hearaid.ui

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.viewmodel.compose.viewModel
import com.hearaid.permission.PermissionHelper
import com.hearaid.ui.screen.MainScreen
import com.hearaid.ui.theme.HearAidTheme
import com.hearaid.ui.viewmodel.HearingAidViewModel

/**
 * 主 Activity：承载 Compose 界面，负责运行时权限申请。
 * 实际的录音/播放逻辑由 [com.hearaid.service.HearingAidService] 前台服务负责。
 */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            HearAidTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    PermissionGate()
                }
            }
        }
    }
}

@Composable
private fun PermissionGate(viewModel: HearingAidViewModel = viewModel()) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsState()

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { result ->
        val hasAudio = result[android.Manifest.permission.RECORD_AUDIO] == true
        val hasBt = PermissionHelper.isBluetoothGranted(context)
        viewModel.setPermissions(hasAudio, hasBt)
    }

    LaunchedEffect(Unit) {
        val missing = PermissionHelper.missingRuntimePermissions(context)
        val hasAudio = PermissionHelper.isAudioGranted(context)
        val hasBt = PermissionHelper.isBluetoothGranted(context)
        viewModel.setPermissions(hasAudio, hasBt)
        if (missing.isNotEmpty()) launcher.launch(missing)
    }

    MainScreen(viewModel = viewModel)
}
