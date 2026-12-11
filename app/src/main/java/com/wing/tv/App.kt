package com.wing.tv

import android.app.Application

/**
 * 应用入口：初始化频道仓库（启动即触发直播源自动更新）
 */
class App : Application() {
    override fun onCreate() {
        super.onCreate()
        Repo.init(this)
    }
}
