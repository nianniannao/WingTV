package com.wing.tv

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.wing.tv.data.SourcePrefs

/**
 * 开机启动接收器：
 * 当系统开机完成且设置中开启「开机启动」时，自动拉起 Wing-TV 主界面。
 * 说明：Android 10+ 对开机直接拉起 Activity 有限制，盒子 / 电视系统
 * （含当贝盒子）通常放行 BOOT_COMPLETED 广播拉起，效果为开机自动进直播。
 */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        if (!SourcePrefs(context).bootStart) return
        try {
            val i = Intent(context, MainActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            context.startActivity(i)
        } catch (e: Exception) {
            // 部分系统限制后台启动，静默失败不影响正常使用
        }
    }
}
