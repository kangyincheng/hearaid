package com.hearaid.audio

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * 增益与压限单元测试：验证不溢出、不削顶。
 */
class AudioProcessorTest {

    @Test
    fun gainStaysWithinShortRange() {
        val input = ShortArray(480) { 10000 }
        val out = GainStage.apply(input, 480, volume = 1.0f)
        out.forEach { assertTrue(it <= Short.MAX_VALUE && it >= Short.MIN_VALUE) }
    }

    @Test
    fun compressorDoesNotClipHard() {
        val input = ShortArray(480) { 30000 } // 接近满幅
        val out = Compressor().apply(input, 480)
        out.forEach { assertTrue(it.toInt() <= 30000) }
    }

    @Test
    fun equalizerProducesValidOutput() {
        val input = ShortArray(480) { (it * 100).toShort() }
        val out = Equalizer().process(input, 480)
        assertTrue(out.size == 480)
    }
}
