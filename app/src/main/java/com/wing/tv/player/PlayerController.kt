package com.wing.tv.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.UnrecognizedInputFormatException
import androidx.media3.exoplayer.upstream.DefaultLoadErrorHandlingPolicy
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.ui.PlayerView
import com.wing.tv.data.Channel

/**
 * ExoPlayer 播放封装：
 * - 播放 HLS/m3u8 直播流
 * - 播放出错自动切换该频道的下一条线路（多线路容错）
 * - 多次失败后回调上层（可用于自动跳到下一频道）
 *
 * 1.4.6 的核心原则：**能重试解决的，绝不换线**。
 * 1.4.5 换线太急，结果是在三条本来都能看的线之间来回跳，越跳越花。
 * 这一版：
 * 1) 缓冲水位回到 20s/60s（1.4.5 压到 8s/30s，比 IPTV 的切片还短，自己把自己饿着了）
 * 2) 同一线路连续失败最多重连 2 次（600ms / 1500ms），第 3 次才换线
 * 3) 记住每条频道「上次真正出过画面的线路」，出事优先回这条，而不是顺序往后跳
 * 4) 看门狗阈值放宽到缓冲 25s、进度 15s 不动，且单次播放最多自动换线 4 次，
 *    超过就停 8 秒回到能看的那条——宁可等，也不在三条线之间弹球
 * 5) 一条线路连续稳定 20 秒，就把它的失败记录清零：好线路不该被历史旧账拖累
 */
class PlayerController(private val context: Context) {

    var onChannelExhausted: ((Channel) -> Unit)? = null
    var onStateChange: ((Boolean) -> Unit)? = null // true=缓冲中
    var onErrorMessage: ((String) -> Unit)? = null

    private var player: ExoPlayer? = null
    private var currentChannel: Channel? = null

    // —— 线路健康度 ——
    private val lineFailStreak = HashMap<String, Int>()   // 连续失败次数
    private val lineCooldown = HashMap<String, Long>()    // 该线路最近一次失败的时间
    private val lastGoodUrl = HashMap<String, String>()   // 频道 → 上次真正播出画面的线路

    // —— 清晰度择优 ——
    private val lowQualityUrls = mutableSetOf<String>()
    private var bestPlayableUrl: String? = null
    private var hqConfirmed = false
    private var qualitySwitchCount = 0

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastPosition = 0L
    private var lastProgressAt = 0L
    private var stableSince = 0L
    private var lastSwitchAt = 0L
    private var autoSwitchCount = 0
    private var stallReported = false
    private var noticeCount = 0

    private val watchdog = object : Runnable {
        override fun run() {
            checkStall()
            mainHandler.postDelayed(this, WATCHDOG_INTERVAL_MS)
        }
    }

    val isPlaying: Boolean get() = player?.isPlaying == true

    fun attach(playerView: PlayerView) {
        // 锁定 16:9 完整显示：IPTV 流常带错误的宽高比标记（被当成 4:3 会显示成窄条，
        // 铺满模式又会放大裁切+变糊），这里强制按 16:9 适配屏幕，画面完整、不变形
        playerView.resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
        // PlayerView 内部的 AspectRatioFrameLayout：强制 16:9，覆盖直播流自带（可能错误的）宽高比标记
        for (i in 0 until playerView.childCount) {
            val child = playerView.getChildAt(i)
            if (child is androidx.media3.ui.AspectRatioFrameLayout) {
                child.setAspectRatio(16f / 9f)
                break
            }
        }
        val p = obtainPlayer()
        playerView.player = p
        startWatchdog()
    }

    private fun obtainPlayer(): ExoPlayer =
        player ?: ExoPlayer.Builder(context)
            .setMediaSourceFactory(buildMediaSourceFactory())
            .setLoadControl(buildLoadControl())
            .build()
            .also { exo ->
                player = exo
                exo.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        onStateChange?.invoke(playbackState == Player.STATE_BUFFERING)
                        if (playbackState == Player.STATE_READY) {
                            lastPosition = exo.currentPosition
                            lastProgressAt = SystemClock.elapsedRealtime()
                            stallReported = false
                        }
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        handlePlaybackError(error)
                    }

                    override fun onVideoSizeChanged(videoSize: VideoSize) {
                        checkQuality(videoSize)
                    }
                })
            }

    /** 网络层：UA / 超时 / 跨协议跳转，是「连接中不动」最主要的两个病根 */
    private fun buildMediaSourceFactory(): DefaultMediaSourceFactory {
        val http = DefaultHttpDataSource.Factory()
            .setUserAgent(USER_AGENT)
            .setConnectTimeoutMs(CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(READ_TIMEOUT_MS)
            .setAllowCrossProtocolRedirects(true)
        val policy = object : DefaultLoadErrorHandlingPolicy(1) {
            override fun getRetryDelayMsFor(loadErrorInfo: LoadErrorHandlingPolicy.LoadErrorInfo): Long =
                if (loadErrorInfo.errorCount <= 1) RETRY_DELAY_MS else C.TIME_UNSET
        }
        return DefaultMediaSourceFactory(http).setLoadErrorHandlingPolicy(policy)
    }

    /**
     * 缓冲水位：IPTV 的切片常见 6～10 秒一个，水位低于一个切片就会永远「加载中」。
     * 1.4.5 把水位压到 8s/30s，等于自己把自己饿着了，这里放回 20s/60s。
     */
    private fun buildLoadControl(): DefaultLoadControl =
        DefaultLoadControl.Builder()
            .setBufferDurationsMs(
                MIN_BUFFER_MS,
                MAX_BUFFER_MS,
                BUFFER_FOR_PLAYBACK_MS,
                BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS
            )
            .setBackBuffer(0, false)
            .build()

    private fun startWatchdog() {
        mainHandler.removeCallbacks(watchdog)
        lastPosition = 0L
        lastProgressAt = SystemClock.elapsedRealtime()
        mainHandler.postDelayed(watchdog, WATCHDOG_INTERVAL_MS)
    }

    fun play(channel: Channel) {
        currentChannel = channel
        lowQualityUrls.clear()
        bestPlayableUrl = null
        hqConfirmed = false
        qualitySwitchCount = 0
        autoSwitchCount = 0
        noticeCount = 0
        lastSwitchAt = 0L
        // 换台是新的开始：上一轮留下的失败记录不该影响这次选线
        lineFailStreak.clear()
        lineCooldown.clear()
        playCurrentUrl()
    }

    /**
     * 清晰度择优：线路实际分辨率低于 720p 时，自动尝试该频道的下一条线路；
     * 若所有线路都不清晰，则回退到第一条能正常播放的线路，保证有画面。
     */
    private fun checkQuality(videoSize: VideoSize) {
        val ch = currentChannel ?: return
        val url = ch.currentUrl
        val h = videoSize.height
        if (h <= 0) return
        if (bestPlayableUrl == null) bestPlayableUrl = url
        if (h >= 720) {           // 720p 及以上视为清晰，保持不动
            hqConfirmed = true
            return
        }
        if (hqConfirmed) return   // 已经用过清晰线路，节目中途变标清也不折腾
        lowQualityUrls.add(url)
        if (qualitySwitchCount >= 2) { restoreBest(ch); return }
        val idx = ch.urls.indexOfFirst { it !in lowQualityUrls }
        if (idx >= 0 && ch.urls[idx] != url) {
            qualitySwitchCount++
            ch.currentUrlIndex = idx
            notify("当前线路清晰度偏低（${h}P），已自动切换到更清晰的线路…")
            playCurrentUrl()
        } else {
            restoreBest(ch)
        }
    }

    /** 所有线路都不清晰时，回到第一条能正常播放的线路 */
    private fun restoreBest(ch: Channel) {
        val best = bestPlayableUrl ?: return
        if (ch.currentUrl != best) {
            ch.currentUrlIndex = ch.urls.indexOf(best).coerceAtLeast(0)
            playCurrentUrl()
        }
    }

    private fun playCurrentUrl() {
        val ch = currentChannel ?: return
        val url = ch.currentUrl
        if (url.isEmpty()) return
        player?.let {
            it.setMediaItem(MediaItem.fromUri(Uri.parse(url)))
            it.prepare()
            it.playWhenReady = true
        }
        lastPosition = 0L
        lastProgressAt = SystemClock.elapsedRealtime()
        stableSince = 0L
        stallReported = false
    }

    fun retry() {
        playCurrentUrl()
    }

    /**
     * 看门狗：只处理「真的没画面」，阈值给足，别把一次正常的重新缓冲当成断流。
     * 缓冲超过 25 秒、或已就绪但进度 15 秒不动，才换线。
     */
    private fun checkStall() {
        val p = player ?: return
        val ch = currentChannel ?: return
        if (!p.playWhenReady) return          // 暂停中不折腾
        val now = SystemClock.elapsedRealtime()
        when (p.playbackState) {
            Player.STATE_BUFFERING -> {
                if (now - lastProgressAt > BUFFER_TIMEOUT_MS) {
                    if (!stallReported) {
                        stallReported = true
                        notify("线路无响应，正在换一条线路…")
                    }
                    switchLine(ch, ch.currentUrl)
                }
            }
            Player.STATE_READY -> {
                val pos = p.currentPosition
                if (pos != lastPosition) {
                    lastPosition = pos
                    lastProgressAt = now
                    if (stableSince == 0L) stableSince = now
                    stallReported = false
                    // 连续稳定 20 秒：这条线路是好的，把历史失败记录一笔勾销
                    if (now - stableSince > STABLE_MS) markHealthy(ch, ch.currentUrl)
                } else if (now - lastProgressAt > STALL_TIMEOUT_MS && !stallReported) {
                    stallReported = true
                    notify("画面卡住了，正在换一条线路…")
                    switchLine(ch, ch.currentUrl)
                }
            }
            else -> Unit
        }
    }

    /** 一条线路播稳了：清掉它的失败记录与冷却，并记为「本频道上次能看的线路」 */
    private fun markHealthy(ch: Channel, url: String) {
        if (url.isEmpty()) return
        lineFailStreak.remove(url)
        lineCooldown.remove(url)
        lastGoodUrl[ch.name] = url
    }

    private fun handlePlaybackError(error: PlaybackException) {
        val ch = currentChannel ?: return
        val url = ch.currentUrl

        // 格式类错误重试没意义，直接换线路
        if (error.cause is UnrecognizedInputFormatException) {
            notify("直播流格式不支持，换线路…")
            switchLine(ch, url)
            return
        }

        val fails = (lineFailStreak[url] ?: 0) + 1
        lineFailStreak[url] = fails

        // 同一条线路先自己救自己两次：600ms、1500ms 后重连。多半是握手抖动或源端 5xx。
        if (fails <= MAX_SAME_LINE_RETRY) {
            val delay = if (fails == 1) 600L else 1_500L
            if (fails == 1) notify("网络抖动，正在重连…")
            mainHandler.postDelayed({
                if (currentChannel === ch && ch.currentUrl == url) playCurrentUrl()
            }, delay)
            return
        }

        switchLine(ch, url)
    }

    /**
     * 换线路。优先级：上次能看的那条 > 顺序里的下一条活线 > 全部阵亡就回上次能看的。
     * 单次播放自动换线超过 4 次就停 8 秒再回好线——源整体在抖的时候，
     * 一直往后跳只会让你看到「切换线路 2/3、3/3、1/3」的循环。
     */
    private fun switchLine(ch: Channel, failedUrl: String) {
        val now = SystemClock.elapsedRealtime()
        lineCooldown[failedUrl] = now
        lineFailStreak.remove(failedUrl)

        if (ch.urls.size <= 1) {
            notify("「${ch.name}」这条线路暂时不通，稍后自动重连…")
            scheduleRetry(ch, RETRY_COOLDOWN_MS)
            return
        }

        if (autoSwitchCount >= MAX_AUTO_SWITCH || now - lastSwitchAt < MIN_SWITCH_INTERVAL_MS) {
            notify("源不稳定，${RETRY_COOLDOWN_MS / 1000} 秒后自动重连…")
            scheduleRetry(ch, RETRY_COOLDOWN_MS)
            return
        }

        val idx = pickNextLine(ch, failedUrl)
        if (idx == null) {
            // 整条频道都试过了：如果曾经有一条能看，就回到它
            val good = lastGoodUrl[ch.name]
            if (good != null) {
                notify("所有线路都失败过，正在回到上次能看的线路…")
                scheduleRetry(ch, RETRY_COOLDOWN_MS, good)
            } else {
                notify("「${ch.name}」所有线路均无法播放")
                onChannelExhausted?.invoke(ch)
            }
            return
        }

        autoSwitchCount++
        lastSwitchAt = now
        ch.currentUrlIndex = idx
        hqConfirmed = false
        qualitySwitchCount = 0
        noticeCount++
        if (noticeCount <= 2) {
            notify("线路故障，正在切换线路 ${idx + 1}/${ch.urls.size}…")
        }
        playCurrentUrl()
    }

    /** 隔一段时间重连（可指定回到某条固定线路），避免疯狂循环换线 */
    private fun scheduleRetry(ch: Channel, delayMs: Long, fixedUrl: String? = null) {
        mainHandler.postDelayed({
            if (currentChannel !== ch) return@postDelayed
            if (fixedUrl != null) {
                val i = ch.urls.indexOf(fixedUrl)
                if (i >= 0) ch.currentUrlIndex = i
            }
            autoSwitchCount = 0
            noticeCount = 0
            lineFailStreak.clear()
            playCurrentUrl()
        }, delayMs)
    }

    private fun pickNextLine(ch: Channel, failedUrl: String): Int? {
        val now = SystemClock.elapsedRealtime()
        // 1. 上次能看的线路，只要不是刚失败的那条、也不在冷却期
        val good = lastGoodUrl[ch.name]
        if (good != null && good != failedUrl && now - (lineCooldown[good] ?: 0L) > COOLDOWN_MS) {
            val i = ch.urls.indexOf(good)
            if (i >= 0) return i
        }
        // 2. 顺序往后找一条不在冷却期的
        for (step in 1 until ch.urls.size) {
            val i = (ch.currentUrlIndex + step) % ch.urls.size
            val u = ch.urls[i]
            if (u == failedUrl) continue
            if (now - (lineCooldown[u] ?: 0L) > COOLDOWN_MS) return i
        }
        // 3. 都在冷却期：清空冷却，回上次能看的，没有就顺序下一条
        ch.urls.forEach { lineCooldown.remove(it) }
        if (good != null) {
            val i = ch.urls.indexOf(good)
            if (i >= 0) return i
        }
        return (ch.currentUrlIndex + 1) % ch.urls.size
    }

    private fun notify(msg: String) {
        onErrorMessage?.invoke(msg)
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        currentChannel = null
    }

    private companion object {
        const val USER_AGENT = "WingTV/1.4.6 (Android; LivePlayer)"

        const val CONNECT_TIMEOUT_MS = 8_000
        const val READ_TIMEOUT_MS = 15_000
        const val RETRY_DELAY_MS = 500L

        // 缓冲水位：必须大于一个 IPTV 切片（常见 6~10 秒）
        const val MIN_BUFFER_MS = 20_000
        const val MAX_BUFFER_MS = 60_000
        const val BUFFER_FOR_PLAYBACK_MS = 2_500
        const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 3_000

        const val MAX_SAME_LINE_RETRY = 2        // 同线最多重连 2 次
        const val MAX_AUTO_SWITCH = 4            // 单次播放最多自动换线 4 次
        const val MIN_SWITCH_INTERVAL_MS = 8_000L // 两次换线至少隔 8 秒
        const val RETRY_COOLDOWN_MS = 8_000L      // 停一停再连
        const val COOLDOWN_MS = 30_000L           // 失败线路冷却
        const val STABLE_MS = 20_000L             // 稳定 20 秒算好线路

        const val WATCHDOG_INTERVAL_MS = 3_000L
        const val BUFFER_TIMEOUT_MS = 25_000L
        const val STALL_TIMEOUT_MS = 15_000L
    }
}