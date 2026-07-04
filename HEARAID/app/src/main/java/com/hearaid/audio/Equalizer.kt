package com.hearaid.audio

/**
 * 多频段均衡器：按听力损失曲线对不同频段增益补偿。
 *
 * 老年性听力损失通常为高频下降（感音神经性），故默认提升高频。
 *
 * 实现：简化为低/中/高三个频段的简易 IIR 滤波器组合。
 * 后续可替换为更精确的 GraphicEQ / 听力图拟合。
 */
class Equalizer(
    /** 低频增益 (dB)，默认略降以减少轰鸣 */
    var lowGainDb: Float = -2f,
    /** 中频增益 (dB) */
    var midGainDb: Float = 3f,
    /** 高频增益 (dB)，补偿高频损失 */
    var highGainDb: Float = 8f,
) {
    // 简单单极点滤波器状态
    private var lowPrev = 0f
    private var highPrev = 0f

    fun process(input: ShortArray, len: Int): ShortArray {
        val alphaLow = 0.95f
        val lowGain  = dbToGain(lowGainDb)
        val midGain  = dbToGain(midGainDb)
        val highGain = dbToGain(highGainDb)

        val out = ShortArray(len)
        for (i in 0 until len) {
            val x = input[i] / 32768f
            // 低通
            lowPrev = alphaLow * lowPrev + (1 - alphaLow) * x
            // 高通 = 原信号 - 低通
            highPrev = x - lowPrev
            // 中频 ≈ 原信号
            val y = lowPrev * lowGain + x * midGain + highPrev * highGain
            out[i] = (y * 32767f).coerceIn(-1f, 1f).let { (it * 32767f).toInt().toShort() }
        }
        return out
    }

    private fun dbToGain(db: Float): Float = Math.pow(10.0, db / 20.0).toFloat()

    /** 根据听力测试结果更新各频段增益。 */
    fun applyHearingProfile(low: Float, mid: Float, high: Float) {
        lowGainDb = low
        midGainDb = mid
        highGainDb = high
    }
}
