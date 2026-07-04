package com.hearaid.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.hearaid.audio.AudioRoute
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "hearaid_settings")

/**
 * 应用默认值：经调校的「最佳默认设置」，听障老人开箱即用；用户可自行微调。
 */
object Defaults {
    const val VOLUME = 0.6f              // 增益档位（映射 1x~30x）
    const val NOISE_REDUCTION = 0.4f     // 降噪强度
    const val LOW_GAIN_DB = -2f          // 低频略降，减少轰鸣
    const val MID_GAIN_DB = 3f           // 中频适度提升（人声区）
    const val HIGH_GAIN_DB = 8f          // 高频补偿（老年性高频损失）
    const val VOICE_FEEDBACK = true      // 默认开启语音报读
    val ROUTE = AudioRoute.A2DP          // 默认高音质模式
}

/**
 * 设置仓库：用 DataStore 持久化音量、降噪、听力档案、路由、语音报读等参数。
 */
class SettingsRepository(private val context: Context) {

    private object Keys {
        val VOLUME = floatPreferencesKey("volume")
        val NOISE_REDUCTION = floatPreferencesKey("noise_reduction")
        val LOW_GAIN = floatPreferencesKey("low_gain_db")
        val MID_GAIN = floatPreferencesKey("mid_gain_db")
        val HIGH_GAIN = floatPreferencesKey("high_gain_db")
        val ROUTE = stringPreferencesKey("route")
        val VOICE_FEEDBACK = booleanPreferencesKey("voice_feedback")
    }

    val volume: Flow<Float> = context.dataStore.data.map { it[Keys.VOLUME] ?: Defaults.VOLUME }
    val noiseReduction: Flow<Float> = context.dataStore.data.map { it[Keys.NOISE_REDUCTION] ?: Defaults.NOISE_REDUCTION }
    val voiceFeedback: Flow<Boolean> = context.dataStore.data.map { it[Keys.VOICE_FEEDBACK] ?: Defaults.VOICE_FEEDBACK }

    val route: Flow<AudioRoute> = context.dataStore.data.map {
        when (it[Keys.ROUTE]) {
            AudioRoute.SCO.name -> AudioRoute.SCO
            else -> Defaults.ROUTE
        }
    }

    val hearingProfile: Flow<HearingProfile> = context.dataStore.data.map {
        HearingProfile(
            lowDb = it[Keys.LOW_GAIN] ?: Defaults.LOW_GAIN_DB,
            midDb = it[Keys.MID_GAIN] ?: Defaults.MID_GAIN_DB,
            highDb = it[Keys.HIGH_GAIN] ?: Defaults.HIGH_GAIN_DB,
        )
    }

    suspend fun setVolume(v: Float) = context.dataStore.edit { it[Keys.VOLUME] = v }
    suspend fun setNoiseReduction(v: Float) = context.dataStore.edit { it[Keys.NOISE_REDUCTION] = v }
    suspend fun setRoute(route: AudioRoute) =
        context.dataStore.edit { it[Keys.ROUTE] = route.name }
    suspend fun setVoiceFeedback(enabled: Boolean) =
        context.dataStore.edit { it[Keys.VOICE_FEEDBACK] = enabled }
    suspend fun setHearingProfile(p: HearingProfile) = context.dataStore.edit {
        it[Keys.LOW_GAIN] = p.lowDb
        it[Keys.MID_GAIN] = p.midDb
        it[Keys.HIGH_GAIN] = p.highDb
    }
}
