package com.hearaid.accessibility

import android.content.Context
import android.speech.tts.TextToSpeech
import android.util.Log
import java.util.Locale

/**
 * 语音报读：为视力不便的老年用户在按键时朗读按钮名称。
 *
 * 使用系统 TextToSpeech，中文播报。单例化管理生命周期。
 */
class VoiceFeedback private constructor(context: Context) {

    private var tts: TextToSpeech? = null
    @Volatile var enabled: Boolean = true
    private var ready = false

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = tts?.setLanguage(Locale.SIMPLIFIED_CHINESE)
                ready = res != TextToSpeech.LANG_MISSING_DATA &&
                        res != TextToSpeech.LANG_NOT_SUPPORTED
                Log.d(TAG, "TTS ready=$ready, langRes=$res")
            } else {
                Log.w(TAG, "TTS init failed status=$status")
            }
        }
    }

    /** 朗读一段文字；若正在朗读则打断后重播。 */
    fun speak(text: String) {
        if (!enabled || !ready) return
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
    }

    fun release() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        ready = false
    }

    companion object {
        private const val TAG = "VoiceFeedback"
        private const val UTTERANCE_ID = "hearaid_feedback"
        @Volatile private var instance: VoiceFeedback? = null

        fun get(context: Context): VoiceFeedback =
            instance ?: synchronized(this) {
                instance ?: VoiceFeedback(context).also { instance = it }
            }
    }
}
