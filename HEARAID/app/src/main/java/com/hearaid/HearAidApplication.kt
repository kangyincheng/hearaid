package com.hearaid

import android.app.Application

/**
 * HEARAID 应用入口。
 *
 * 职责：
 * - 初始化全局状态（设置仓库、音频配置等）。
 * - 后续可在此接入依赖注入。
 */
class HearAidApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        instance = this
    }

    companion object {
        lateinit var instance: HearAidApplication
            private set
    }
}
