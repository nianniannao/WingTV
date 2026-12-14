package com.wing.tv

import android.app.Activity
import android.app.UiModeManager
import android.content.Intent
import android.content.res.Configuration
import android.os.Bundle
import com.wing.tv.data.ChannelCache
import com.wing.tv.data.ChannelRepository
import com.wing.tv.ui.MobilePlayerActivity
import com.wing.tv.ui.SettingsActivity
import com.wing.tv.ui.TvPlayerActivity

/**
 * 应用全局单例仓库
 */
object Repo {
    lateinit var repository: ChannelRepository
        private set

    fun init(context: android.content.Context) {
        ChannelCache.init(context.filesDir)
        if (!::repository.isInitialized) {
            repository = ChannelRepository(context.applicationContext)
        }
    }
}

/**
 * 启动入口：根据设备类型自动路由到电视版或手机版播放界面
 */
class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Repo.init(applicationContext)

        val target = if (isTvDevice()) TvPlayerActivity::class.java else MobilePlayerActivity::class.java
        startActivity(Intent(this, target))
        finish()
    }

    private fun isTvDevice(): Boolean {
        val uiModeManager = getSystemService(UI_MODE_SERVICE) as UiModeManager
        if (uiModeManager.currentModeType == Configuration.UI_MODE_TYPE_TELEVISION) return true
        // 当贝盒子等部分盒子未上报 TELEVISION 模式，辅助判断：无触摸屏
        return !packageManager.hasSystemFeature(android.content.pm.PackageManager.FEATURE_TOUCHSCREEN)
    }
}
