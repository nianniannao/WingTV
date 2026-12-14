package com.wing.tv.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 订阅直播源 */
data class Source(
    val name: String,
    val url: String,
    var enabled: Boolean = true,
    var lastUpdate: String = "",
    var channelCount: Int = 0
)

/**
 * 直播源订阅与设置持久化（SharedPreferences + JSON）
 */
class SourcePrefs(context: Context) {

    private val sp = context.getSharedPreferences("wingtv_sources", Context.MODE_PRIVATE)

    // ---- 内置默认订阅源（可在设置中增删）----
    companion object {
        // 注：仅保留实测可访问的直播源；官方央视网页流受 DRM 保护无法内嵌，
        // 央视频道由内置频道 + 以下聚合源（自动更新）提供。
        val DEFAULT_SOURCES = listOf(
            Source("iptv-org 中国频道", "https://iptv-org.github.io/iptv/countries/cn.m3u"),
            Source("iptv-org 亚洲频道", "https://iptv-org.github.io/iptv/regions/asia.m3u")
        )
        const val KEY_SOURCES = "sources_json"
        const val KEY_CUSTOM = "custom_channels_json"
        const val KEY_UPDATE_INTERVAL_HOURS = "update_interval_hours"
        const val KEY_LAST_AUTO_UPDATE = "last_auto_update"
        const val KEY_LAST_CHANNEL = "last_channel_name"
        const val KEY_SHOW_BUILTIN = "show_builtin_cctv"
        const val KEY_BOOT_START = "boot_start"
        const val KEY_FAVORITES = "favorite_channels"
    }

    /** 是否显示内置央视频道 */
    var showBuiltinCctv: Boolean
        get() = sp.getBoolean(KEY_SHOW_BUILTIN, true)
        set(value) = sp.edit().putBoolean(KEY_SHOW_BUILTIN, value).apply()

    fun getSources(): MutableList<Source> {
        val json = sp.getString(KEY_SOURCES, null) ?: return DEFAULT_SOURCES.toMutableList()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Source(
                    o.optString("name", "订阅源"),
                    o.getString("url"),
                    o.optBoolean("enabled", true),
                    o.optString("lastUpdate", ""),
                    o.optInt("channelCount", 0)
                )
            }.toMutableList()
        } catch (e: Exception) {
            DEFAULT_SOURCES.toMutableList()
        }
    }

    fun saveSources(sources: List<Source>) {
        val arr = JSONArray()
        sources.forEach {
            arr.put(JSONObject()
                .put("name", it.name)
                .put("url", it.url)
                .put("enabled", it.enabled)
                .put("lastUpdate", it.lastUpdate)
                .put("channelCount", it.channelCount))
        }
        sp.edit().putString(KEY_SOURCES, arr.toString()).apply()
    }

    // ---- 用户手动添加的自定义频道 ----
    fun getCustomChannels(): MutableList<Pair<String, String>> {
        val json = sp.getString(KEY_CUSTOM, null) ?: return mutableListOf()
        return try {
            val arr = JSONArray(json)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                o.getString("name") to o.getString("url")
            }.toMutableList()
        } catch (e: Exception) {
            mutableListOf()
        }
    }

    fun saveCustomChannels(list: List<Pair<String, String>>) {
        val arr = JSONArray()
        list.forEach { arr.put(JSONObject().put("name", it.first).put("url", it.second)) }
        sp.edit().putString(KEY_CUSTOM, arr.toString()).apply()
    }

    // ---- 自动更新设置 ----
    var updateIntervalHours: Int
        get() = sp.getInt(KEY_UPDATE_INTERVAL_HOURS, 6)
        set(value) = sp.edit().putInt(KEY_UPDATE_INTERVAL_HOURS, value).apply()

    var lastAutoUpdate: Long
        get() = sp.getLong(KEY_LAST_AUTO_UPDATE, 0L)
        set(value) = sp.edit().putLong(KEY_LAST_AUTO_UPDATE, value).apply()

    /** 是否到达自动更新时间 */
    fun shouldAutoUpdate(): Boolean {
        if (lastAutoUpdate == 0L) return true
        val elapsed = System.currentTimeMillis() - lastAutoUpdate
        return elapsed >= updateIntervalHours * 3600_000L
    }

    fun markAutoUpdated() {
        lastAutoUpdate = System.currentTimeMillis()
    }

    fun nowStr(): String =
        SimpleDateFormat("MM-dd HH:mm", Locale.CHINA).format(Date())

    // ---- 记住上次观看的频道 ----
    var lastChannelName: String?
        get() = sp.getString(KEY_LAST_CHANNEL, null)
        set(value) = sp.edit().putString(KEY_LAST_CHANNEL, value).apply()

    // ---- 开机启动 ----
    var bootStart: Boolean
        get() = sp.getBoolean(KEY_BOOT_START, true)
        set(value) = sp.edit().putBoolean(KEY_BOOT_START, value).apply()

    // ---- 我的最爱（收藏频道） ----
    fun getFavorites(): Set<String> = sp.getStringSet(KEY_FAVORITES, emptySet()) ?: emptySet()

    fun isFavorite(channelName: String): Boolean = channelName in getFavorites()

    fun toggleFavorite(channelName: String): Boolean {
        val set = getFavorites().toMutableSet()
        val nowFav = if (channelName in set) {
            set.remove(channelName)
            false
        } else {
            set.add(channelName)
            true
        }
        sp.edit().putStringSet(KEY_FAVORITES, set).apply()
        return nowFav
    }
}
