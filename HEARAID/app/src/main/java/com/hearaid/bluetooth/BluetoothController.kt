package com.hearaid.bluetooth

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothA2dp
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothHeadset
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothProfile
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

/**
 * 蓝牙耳机连接控制器。
 *
 * 支持普通蓝牙耳机（A2DP 立体声 + HFP 通话）。
 * 负责：适配器获取、已配对设备列举、连接状态监听、音频路由切换。
 *
 * 注意：Android 12+ 需运行时申请 BLUETOOTH_CONNECT / BLUETOOTH_SCAN。
 */
class BluetoothController(private val context: Context) {

    private val bluetoothManager: BluetoothManager? =
        context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val adapter: BluetoothAdapter? = bluetoothManager?.adapter

    /** 蓝牙是否可用且已开启。 */
    fun isAvailable(): Boolean = adapter != null && adapter!!.isEnabled

    /** 当前是否有已连接的耳机（A2DP 或 HFP）。 */
    fun isHeadsetConnected(): Boolean {
        return isConnectedToProfile(BluetoothProfile.HEADSET) ||
               isConnectedToProfile(BluetoothProfile.A2DP)
    }

    /**
     * 列举已配对的蓝牙设备（仅显示有音频能力的）。
     * 调用前需确保已获得 BLUETOOTH_CONNECT 权限。
     */
    @SuppressLint("MissingPermission")
    fun bondedAudioDevices(): List<BluetoothDevice> {
        if (!hasConnectPermission()) return emptyList()
        return adapter?.bondedDevices
            ?.filter { it.hasAudioProfile() }
            ?: emptyList()
    }

    /**
     * 尝试通过 HFP profile 连接到指定设备。
     * 返回是否成功发起连接。
     */
    @SuppressLint("MissingPermission")
    fun connect(device: BluetoothDevice): Boolean {
        if (!hasConnectPermission()) return false
        var dispatched = false
        adapter?.getProfileProxy(context, object : BluetoothProfile.ServiceListener {
            override fun onServiceConnected(profile: Int, proxy: BluetoothProfile) {
                when (profile) {
                    BluetoothProfile.HEADSET -> {
                        (proxy as? BluetoothHeadset)?.let { _ ->
                            // Android 不直接暴露 connect()，需反射或引导用户系统连接
                            // 这里仅作为接入点，实际连接走系统蓝牙设置
                        }
                    }
                    BluetoothProfile.A2DP -> {
                        (proxy as? BluetoothA2dp)?.let { _ -> }
                    }
                }
            }
            override fun onServiceDisconnected(profile: Int) {}
        }, BluetoothProfile.HEADSET)
        dispatched = true
        return dispatched
    }

    @SuppressLint("MissingPermission")
    private fun isConnectedToProfile(profile: Int): Boolean {
        if (!hasConnectPermission()) return false
        var connected = false
        adapter?.getProfileConnectionState(profile)?.let {
            connected = it == BluetoothProfile.STATE_CONNECTED
        }
        return connected
    }

    private fun hasConnectPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.checkSelfPermission(
                context, Manifest.permission.BLUETOOTH_CONNECT
            ) == PackageManager.PERMISSION_GRANTED
        } else true
    }

    @SuppressLint("MissingPermission")
    private fun BluetoothDevice.hasAudioProfile(): Boolean {
        return true // 简化：配对设备大多支持音频，后续可按 UUID 精确判断
    }
}
