package com.wing.tv.data

import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * 频道列表本地缓存（文件存储，应用重启秒开）
 */
object ChannelCache {

    private fun cacheFile(): File =
        File(File(System.getProperty("java.io.tmpdir") ?: "/tmp"), "wingtv_channels.json")

    // Android 环境下应使用 context.filesDir，这里通过 init 传入
    private lateinit var dir: File

    fun init(filesDir: File) {
        dir = filesDir
    }

    fun load(): List<Channel> {
        if (!::dir.isInitialized) return emptyList()
        val f = File(dir, "wingtv_channels.json")
        if (!f.exists()) return emptyList()
        return try {
            val arr = JSONArray(f.readText())
            (0 until arr.length()).mapNotNull { i ->
                val o = arr.getJSONObject(i)
                val urls = mutableListOf<String>()
                val uarr = o.getJSONArray("urls")
                (0 until uarr.length()).forEach { j -> urls.add(uarr.getString(j)) }
                if (urls.isEmpty()) null
                else Channel(
                    o.getString("name"),
                    urls,
                    o.optString("category", ""),
                    o.optInt("cur", 0).coerceIn(0, urls.size - 1)
                )
            }
        } catch (e: Exception) {
            emptyList()
        }
    }

    fun save(list: List<Channel>) {
        if (!::dir.isInitialized) return
        try {
            val arr = JSONArray()
            list.forEach { ch ->
                val uarr = JSONArray()
                ch.urls.forEach { uarr.put(it) }
                arr.put(JSONObject()
                    .put("name", ch.name)
                    .put("category", ch.category)
                    .put("cur", ch.currentUrlIndex)
                    .put("urls", uarr))
            }
            File(dir, "wingtv_channels.json").writeText(arr.toString())
        } catch (_: Exception) {
        }
    }
}
