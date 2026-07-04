package com.hearaid.audio

/**
 * 实时音频处理器：对采集到的 PCM 短整型数据做逐帧处理。
 *
 * 处理链（顺序）：
 *  1. [GainStage]      —— 整体音量放大（核心，听障补偿）
 *  2. [NoiseGate]      —— 简单噪声门限，抑制环境底噪
 * 3. [Equalizer]       —— 多频段均衡，按听力曲线补偿高低频
 * 4. [Compressor]      —— 动态范围压缩，保护听力避免骤响
 *
 * 所有算法均为轻量时域/简单频域实现，保证实时性。
 */
class AudioProcessor(
    var volume: Float = 0.6f,
    var noiseReduction: Float = 0.4f,
    private val equalizer: Equalizer = Equalizer(),
    private val compressor: Compressor = Compressor(),
) {

    fun process(input: ShortArray, len: Int): ShortArray {
        // 1. 增益
        var out = GainStage.apply(input, len, volume)
        // 2. 噪声门限
        out = NoiseGate.apply(out, len, noiseReduction)
        // 3. 均衡（按听力曲线补偿）
        out = equalizer.process(out, len)
        // 4. 压限，保护听力
        out = compressor.apply(out, len)
        return out
    }

    /** 根据听力测试结果更新各频段增益（dB）。 */
    fun applyHearingProfile(low: Float, mid: Float, high: Float) {
        equalizer.applyHearingProfile(low, mid, high)
    }
}
