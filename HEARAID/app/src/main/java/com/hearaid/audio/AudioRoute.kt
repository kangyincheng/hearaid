package com.hearaid.audio

/**
 * 音频输出路由模式。
 *
 * - [A2DP]：媒体通道，音质好，但延迟较高（约 150~250ms），适合听音乐/看电视。
 * - [SCO]：通话通道，延迟低（约 50ms），但音质为窄带，适合对话场景。
 *
 * 用户可在设置中按场景切换。
 */
enum class AudioRoute(val label: String, val description: String) {
    A2DP("高音质模式", "音质好，延迟稍高，适合听音乐看电视"),
    SCO("低延迟模式", "延迟低，适合面对面对话")
}
