package com.wing.tv.data

import android.content.Context
import android.os.Handler
import android.os.Looper
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.Executors

/**
 * 频道仓库：
 * - 从启用的订阅源抓取 M3U 并解析合并
 * - 合并用户自定义频道
 * - 支持启动时自动更新 + 周期性后台自动更新（直播源自动更新功能）
 */
class ChannelRepository(context: Context) {

    private companion object {
        /** 单个订阅源的单次超时（12s 太长，一个死源就能把「更新」拖到没耐心） */
        const val SOURCE_TIMEOUT_MS = 9_000

        /** 等一个源结果的最长时间，超时就当它失败，不影响其它源 */
        const val SOURCE_WAIT_MS = 12_000L
    }

    private val prefs = SourcePrefs(context)
    private val executor = Executors.newSingleThreadExecutor()
    // 订阅源并发抓取：4 个源同时拉，单个慢源不再拖住整次刷新
    private val ioPool = Executors.newFixedThreadPool(4)
    private val mainHandler = Handler(Looper.getMainLooper())

    /** 频道列表（订阅源频道 + 自定义频道），主线程读取 */
    @Volatile
    var channels: List<Channel> = emptyList()
        private set

    @Volatile
    var lastUpdateSummary: String = "尚未更新"
        private set

    private var autoUpdateRunnable: Runnable? = null

    fun getPrefs(): SourcePrefs = prefs

    /** 启动时调用：立即加载缓存，并按需触发自动更新 */
    fun init(onUpdated: () -> Unit) {
        loadFromCache()
        if (prefs.shouldAutoUpdate()) {
            refreshAllSources { _, _ ->
                prefs.markAutoUpdated()
                onUpdated()
            }
        }
        startPeriodicAutoUpdate(onUpdated)
    }

    /** 周期性后台自动更新 */
    fun startPeriodicAutoUpdate(onUpdated: () -> Unit) {
        stopPeriodicAutoUpdate()
        val r = object : Runnable {
            override fun run() {
                if (prefs.shouldAutoUpdate()) {
                    refreshAllSources { _, _ ->
                        prefs.markAutoUpdated()
                        onUpdated()
                    }
                }
                mainHandler.postDelayed(this, 15 * 60_000L) // 每 15 分钟检查一次是否到期
            }
        }
        autoUpdateRunnable = r
        mainHandler.postDelayed(r, 15 * 60_000L)
    }

    fun stopPeriodicAutoUpdate() {
        autoUpdateRunnable?.let { mainHandler.removeCallbacks(it) }
        autoUpdateRunnable = null
    }

    private fun loadFromCache() {
        val cached = ChannelCache.load()
        // 始终注入内置央视频道（官网频道阵容）
        val builtin = if (prefs.showBuiltinCctv)
            CctvChannels.CHANNELS.map { Channel(it.name, it.urls.toMutableList(), it.category) }
        else emptyList()
        val merged = LinkedHashMap<String, Channel>()
        builtin.forEach { merged[it.name] = it }
        cached.forEach { ch ->
            val exist = merged[ch.name]
            if (exist == null) merged[ch.name] = ch
            else ch.urls.forEach { u -> if (u !in exist.urls) exist.urls.add(u) }
        }
        if (merged.isNotEmpty()) {
            channels = merged.values.toList()
            lastUpdateSummary = "已加载缓存 ${cached.size} 个频道"
        } else {
            // 首次启动无缓存，同步刷新一次
            refreshAllSources { _, _ -> }
        }
    }

    /**
     * 抓取所有启用的订阅源并合并结果。
     * 频道顺序：内置央视频道 → 订阅源频道 → 自定义频道。
     * callback: (成功与否, 摘要信息)
     */
    fun refreshAllSources(callback: (Boolean, String) -> Unit) {
        executor.execute {
            val sources = prefs.getSources()
            val enabledSources = sources.filter { it.enabled }
            val merged = LinkedHashMap<String, Channel>()
            var okCount = 0
            var failCount = 0

            // 1. 内置央视频道（官网频道阵容，始终可用，无需网络）
            if (prefs.showBuiltinCctv) {
                CctvChannels.CHANNELS.forEach { ch ->
                    merged[ch.name] = Channel(ch.name, ch.urls.toMutableList(), ch.category)
                }
            }

            // 2. 订阅源频道（并发抓取 + 单源重试，避免一个慢源拖垮整次更新，
            //    也避免某个源偶发超时就被判死刑——那是「频道忽然少了几个」的主要来源）
            val fetched = HashMap<String, List<Channel>>()
            if (enabledSources.isNotEmpty()) {
                val futures = enabledSources.map { src ->
                    ioPool.submit(java.util.concurrent.Callable {
                        src.url to try {
                            M3UParser.parse(httpGetWithRetry(src.url, timeoutMs = SOURCE_TIMEOUT_MS))
                        } catch (e: Exception) {
                            null
                        }
                    })
                }
                futures.forEachIndexed { i, f ->
                    val src = enabledSources[i]
                    val result = try {
                        f.get(SOURCE_WAIT_MS, java.util.concurrent.TimeUnit.MILLISECONDS)
                    } catch (e: Exception) {
                        f.cancel(true)
                        null
                    }
                    val parsed = result?.second
                    if (parsed != null && parsed.isNotEmpty()) {
                        fetched[src.url] = parsed
                        src.lastUpdate = prefs.nowStr()
                        src.channelCount = parsed.size
                        okCount++
                    } else {
                        failCount++
                        src.lastUpdate = "${prefs.nowStr()} 失败"
                    }
                }
            }
            // 合并顺序固定为「源在设置中的顺序」，保证每次刷新频道顺序一致（并发抓取不乱序）
            enabledSources.forEach { src ->
                fetched[src.url]?.forEach { ch ->
                    val exist = merged[ch.name]
                    if (exist == null) merged[ch.name] = ch
                    else ch.urls.forEach { u -> if (u !in exist.urls) exist.urls.add(u) }
                }
            }

            // 3. 用户自定义频道（优先级最高，去重时保留自定义）
            prefs.getCustomChannels().forEach { (name, url) ->
                val exist = merged[name]
                if (exist == null) merged[name] = Channel(name, mutableListOf(url))
                else if (url !in exist.urls) exist.urls.add(0, url)
            }

            val list = merged.values.toList()
            if (list.isNotEmpty()) {
                channels = list
                ChannelCache.save(list)
            }
            val summary = "成功 $okCount 个源，失败 $failCount 个，共 ${channels.size} 个频道"
            if (okCount > 0 || channels.isNotEmpty()) {
                lastUpdateSummary = summary
                prefs.saveSources(sources) // 持久化各源的更新时间与频道数
                mainHandler.post { callback(true, summary) }
            } else {
                lastUpdateSummary = "更新失败：$summary"
                mainHandler.post { callback(false, summary) }
            }
        }
    }

    /** 按名称查找频道下标 */
    fun indexOfChannel(name: String?): Int =
        channels.indexOfFirst { it.name == name }.takeIf { it >= 0 } ?: 0

    private fun httpGetWithRetry(urlStr: String, timeoutMs: Int, attempts: Int = 2): String {
        var lastError: Exception? = null
        for (i in 1..attempts) {
            try {
                return httpGet(urlStr, timeoutMs)
            } catch (e: Exception) {
                lastError = e
                if (i < attempts) {
                    try { Thread.sleep(300) } catch (_: InterruptedException) { }
                }
            }
        }
        throw lastError ?: RuntimeException("未知错误")
    }

    private fun httpGet(urlStr: String, timeoutMs: Int): String {
        // 本地导入的直播源文件（file:// 形式，由设置中的「从本地文件导入」生成）
        if (urlStr.startsWith("file://")) {
            val path = urlStr.removePrefix("file://")
            val f = java.io.File(path)
            if (!f.exists()) throw RuntimeException("本地文件不存在")
            return f.readText(Charsets.UTF_8)
        }
        val conn = URL(urlStr).openConnection() as HttpURLConnection
        conn.connectTimeout = timeoutMs
        conn.readTimeout = timeoutMs
        // 跟随 302 跳转（GitHub / 图床 / 短链形式的直播源基本都是跳转）
        conn.instanceFollowRedirects = true
        // 使用浏览器 UA，兼容部分对 UA 敏感的直播源
        conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36")
        conn.setRequestProperty("Accept", "*/*")
        // 不要求压缩：部分源返回 gzip 但没正确声明，解出来是乱码，频道直接消失
        conn.setRequestProperty("Accept-Encoding", "identity")
        try {
            val code = conn.responseCode
            if (code !in 200..299) throw RuntimeException("HTTP $code")
            return conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
        } finally {
            conn.disconnect()
        }
    }
}
