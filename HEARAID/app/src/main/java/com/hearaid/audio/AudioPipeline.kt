package com.hearaid.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.AudioTrack
import android.media.MediaRecorder
import android.util.Log

/**
 * 全局音频参数。
 *
 * 设计要点（低延迟）：
 * - 采样率 48kHz：A2DP 默认；SCO 通话为 8/16k，管线会按路由动态切换。
 * - 单声道：助听场景不需要立体声，减少一半数据量。
 * - 16bit PCM：AudioRecord/AudioTrack 原生支持，处理简单。
 * - 分块取小粒度，压低端到端延迟（A2DP 目标 < 250ms，SCO 目标 < 80ms）。
 */
object AudioConfig {
    const val SAMPLE_RATE_A2DP = 48000
    const val SAMPLE_RATE_SCO = 16000
    const val CHANNEL_IN = AudioFormat.CHANNEL_IN_MONO
    const val CHANNEL_OUT = AudioFormat.CHANNEL_OUT_MONO
    const val ENCODING = AudioFormat.ENCODING_PCM_16BIT

    /** 每帧约 10ms 的采样数。 */
    fun frameSize(route: AudioRoute): Int =
        if (route == AudioRoute.SCO) 160 else 480
}

/**
 * 音频管线：把「麦克风采集 → 实时处理 → 蓝牙耳机播放」串成一条线程。
 *
 * 支持运行时切换 [AudioRoute]（A2DP / SCO）与下发处理参数。
 * 运行在专用线程内，避免阻塞 UI。start/stop 可重复调用。
 */
class AudioPipeline(
    private val context: Context,
    private val processor: AudioProcessor = AudioProcessor(),
) {

    @Volatile var route: AudioRoute = AudioRoute.A2DP
        private set

    @Volatile private var running = false
    private var thread: Thread? = null
    private var recorder: AudioRecord? = null
    private var player: AudioTrack? = null
    private val audioManager: AudioManager =
        context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /** 切换路由：会重启管线以应用新采样率与 SCO 状态。 */
    fun setRoute(newRoute: AudioRoute) {
        if (newRoute == route) return
        val wasRunning = running
        if (wasRunning) stopInternal()
        route = newRoute
        applySco(newRoute == AudioRoute.SCO)
        if (wasRunning) start()
    }

    /** 运行时下发处理参数（线程安全读取）。 */
    fun setParams(volume: Float, noiseReduction: Float) {
        processor.volume = volume
        processor.noiseReduction = noiseReduction
    }

    fun setHearingProfile(low: Float, mid: Float, high: Float) {
        processor.applyHearingProfile(low, mid, high)
    }

    fun start() {
        if (running) return
        running = true
        thread = Thread({ runLoop() }, "HearAid-Pipeline").apply { start() }
    }

    fun stop() {
        stopInternal()
        applySco(false)
    }

    private fun stopInternal() {
        running = false
        thread?.interrupt()
        try { thread?.join(500) } catch (_: InterruptedException) {}
        thread = null
    }

    private fun runLoop() {
        val sampleRate = if (route == AudioRoute.SCO) AudioConfig.SAMPLE_RATE_SCO else AudioConfig.SAMPLE_RATE_A2DP
        val frame = AudioConfig.frameSize(route)

        val minBufIn = AudioRecord.getMinBufferSize(sampleRate, AudioConfig.CHANNEL_IN, AudioConfig.ENCODING)
        val minBufOut = AudioTrack.getMinBufferSize(sampleRate, AudioConfig.CHANNEL_OUT, AudioConfig.ENCODING)
        if (minBufIn <= 0 || minBufOut <= 0) {
            Log.e(TAG, "min buffer 无效 in=$minBufIn out=$minBufOut")
            running = false
            return
        }

        recorder = AudioRecord(
            MediaRecorder.AudioSource.VOICE_COMMUNICATION,
            sampleRate,
            AudioConfig.CHANNEL_IN,
            AudioConfig.ENCODING,
            (minBufIn * 2).coerceAtLeast(frame * 4)
        )
        player = AudioTrack.Builder()
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(if (route == AudioRoute.SCO) AudioAttributes.USAGE_VOICE_COMMUNICATION
                              else AudioAttributes.USAGE_MEDIA)
                    .setContentType(if (route == AudioRoute.SCO) AudioAttributes.CONTENT_TYPE_SPEECH
                                    else AudioAttributes.CONTENT_TYPE_SPEECH)
                    .build()
            )
            .setAudioFormat(
                AudioFormat.Builder()
                    .setSampleRate(sampleRate)
                    .setChannelMask(AudioConfig.CHANNEL_OUT)
                    .setEncoding(AudioConfig.ENCODING)
                    .build()
            )
            .setBufferSizeInBytes(minBufOut * 2)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_LOW_LATENCY)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .build()

        if (recorder?.state != AudioRecord.STATE_INITIALIZED) {
            Log.e(TAG, "AudioRecord 初始化失败")
            release()
            running = false
            return
        }
        if (player?.state != AudioTrack.STATE_INITIALIZED) {
            Log.e(TAG, "AudioTrack 初始化失败")
            release()
            running = false
            return
        }

        Log.d(TAG, "管线启动 route=$route sr=$sampleRate frame=$frame")
        recorder?.startRecording()
        player?.play()

        val chunk = ShortArray(frame)
        while (running && !Thread.currentThread().isInterrupted) {
            val read = recorder?.read(chunk, 0, chunk.size) ?: -1
            if (read <= 0) continue
            val out = processor.process(chunk, read)
            player?.write(out, 0, read)
        }
        release()
    }

    /** 开关蓝牙 SCO 通话通道。 */
    private fun applySco(enable: Boolean) {
        try {
            audioManager.mode = if (enable) AudioManager.MODE_IN_COMMUNICATION
                                else AudioManager.MODE_NORMAL
            if (enable) {
                audioManager.isBluetoothScoOn = true
                audioManager.startBluetoothSco()
            } else {
                audioManager.stopBluetoothSco()
                audioManager.isBluetoothScoOn = false
            }
        } catch (e: Exception) {
            Log.w(TAG, "SCO 切换异常", e)
        }
    }

    /** 当前是否有蓝牙耳机作为输出设备。 */
    fun isBluetoothOutputActive(): Boolean {
        return try {
            audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
                .any { it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                       it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO }
        } catch (e: Exception) {
            false
        }
    }

    private fun release() {
        try { recorder?.stop() } catch (_: IllegalStateException) {}
        try { player?.stop() } catch (_: IllegalStateException) {}
        recorder?.release(); recorder = null
        player?.release(); player = null
    }

    companion object {
        private const val TAG = "AudioPipeline"
    }
}
