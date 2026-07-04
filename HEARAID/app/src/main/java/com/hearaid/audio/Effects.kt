package com.hearaid.audio

import kotlin.math.min
import kotlin.math.roundToInt

/**
 * 增益放大：将 0..1 的音量系数映射为线性增益并逐样本乘加，限幅防溢出。
 */
object GainStage {
    /** volume 0..1 → gain 1x..30x */
    fun apply(input: ShortArray, len: Int, volume: Float): ShortArray {
        val gain = 1f + volume * 29f
        val out = ShortArray(len)
        for (i in 0 until len) {
            val scaled = input[i] * gain
            out[i] = scaled.toInt().coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
        }
        return out
    }
}

/**
 * 噪声门限：低于阈值的样本置零，抑制持续底噪；strength 越大阈值越高。
 */
object NoiseGate {
    fun apply(input: ShortArray, len: Int, strength: Float): ShortArray {
        val threshold = (strength * 1500f).toInt()
        val out = ShortArray(len)
        for (i in 0 until len) {
            out[i] = if (kotlin.math.abs(input[i].toInt()) < threshold) 0 else input[i]
        }
        return out
    }
}

/**
 * 动态范围压缩器：超过阈值的信号被压缩，避免骤响刺耳，保护残余听力。
 * 简单实现：基于阈值的软拐点压缩。
 */
class Compressor(
    private val threshold: Int = 12000,   // -4dB 左右
    private val ratio: Float = 3f,        // 3:1 压缩
) {
    fun apply(input: ShortArray, len: Int): ShortArray {
        val out = ShortArray(len)
        for (i in 0 until len) {
            val s = input[i].toInt()
            out[i] = if (kotlin.math.abs(s) > threshold) {
                val sign = if (s >= 0) 1 else -1
                val over = kotlin.math.abs(s) - threshold
                val compressed = threshold + (over / ratio).toInt()
                (sign * compressed).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
            } else s.toShort()
        }
        return out
    }
}
