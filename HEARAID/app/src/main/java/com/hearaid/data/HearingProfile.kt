package com.hearaid.data

/**
 * 听力档案：记录用户在各频段的听力损失，用于驱动均衡器补偿。
 *
 * @param lowDb  低频损失 (dB)，正值表示需放大
 * @param midDb  中频损失 (dB)
 * @param highDb 高频损失 (dB)
 * @param name   档案名称（如「默认」「左耳」「右耳」）
 */
data class HearingProfile(
    val name: String = "默认",
    val lowDb: Float = -2f,
    val midDb: Float = 3f,
    val highDb: Float = 8f,
    val maxSafeGainDb: Float = 24f,
)
