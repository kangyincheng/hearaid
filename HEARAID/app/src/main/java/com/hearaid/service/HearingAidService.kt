package com.hearaid.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.os.Binder
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import com.hearaid.R
import com.hearaid.audio.AudioPipeline
import com.hearaid.audio.AudioRoute

/**
 * 助听器前台服务。
 *
 * 职责：
 * - 以 foreground service 形式常驻，保证录音/播放不被系统回收。
 * - 持有 [AudioPipeline]，串起 采集 → 处理 → 播放。
 * - 通过 [LocalBinder] 暴露 start/stop 与参数下发接口给 ViewModel。
 *
 * foregroundServiceType = microphone（见 AndroidManifest）。
 */
class HearingAidService : Service() {

    private var pipeline: AudioPipeline? = null
    @Volatile private var started = false

    inner class LocalBinder : Binder() {
        val service: HearingAidService get() = this@HearingAidService
    }

    private val binder = LocalBinder()

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onBind(intent: Intent?): IBinder = binder

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, buildNotification())
        when (intent?.action) {
            ACTION_START -> startPipeline()
            ACTION_STOP -> { stopPipeline(); stopForeground(STOP_FOREGROUND_REMOVE) }
        }
        return START_STICKY
    }

    fun startPipeline() {
        if (pipeline == null) pipeline = AudioPipeline(applicationContext)
        pipeline?.start()
        started = true
    }

    fun stopPipeline() {
        pipeline?.stop()
        started = false
    }

    fun isRunning(): Boolean = started

    fun setRoute(route: AudioRoute) = pipeline?.setRoute(route)

    fun setParams(volume: Float, noiseReduction: Float) =
        pipeline?.setParams(volume, noiseReduction)

    fun setHearingProfile(low: Float, mid: Float, high: Float) =
        pipeline?.setHearingProfile(low, mid, high)

    fun isBluetoothOutputActive(): Boolean =
        pipeline?.isBluetoothOutputActive() ?: false

    override fun onDestroy() {
        super.onDestroy()
        stopPipeline()
        pipeline = null
    }

    private fun buildNotification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notif_title))
            .setContentText(getString(R.string.notif_text))
            .setSmallIcon(android.R.drawable.ic_lock_silent_mode_off)
            .setOngoing(true)
            .build()

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notif_channel_name),
                NotificationManager.IMPORTANCE_LOW
            )
            getSystemService(NotificationManager::class.java).createNotificationChannel(channel)
        }
    }

    companion object {
        private const val CHANNEL_ID = "hearaid_service"
        private const val NOTIFICATION_ID = 1
        const val ACTION_START = "com.hearaid.action.START"
        const val ACTION_STOP = "com.hearaid.action.STOP"
    }
}
