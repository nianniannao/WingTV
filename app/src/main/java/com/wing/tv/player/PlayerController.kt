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
 * 1.4.5 针对「卡在连接中 / 线路断流」做了四件事：
 * 1) 自定义 DataSource：锁定 UA、缩短连接/读取超时、允许 http→https 跨协议跳转
 *    （大量直播源用 302 跳到 https，ExoPlayer 默认拒绝，表现就是永远「连接中」）
 * 2) 自定义错误处理策略：同一线路先快速重试 1 次（400ms），失败立刻换线，不在坏线路上死等
 * 3) 线路冷却表：刚失败过的线路 45 秒内不再被优先选中，换线能真正换到活线
 * 4) 看门狗：不止盯「缓冲太久」，还盯「READY 但进度不动」的假播放，两种都主动换线
 */
class PlayerController(private val context: Context) {

    var onChannelExhausted: ((Channel) -> Unit)? = null
    var onStateChange: ((Boolean) -> Unit)? = null // true=缓冲中
    var onErrorMessage: ((String) -> Unit)? = null

    private var player: ExoPlayer? = null
    private var currentChannel: Channel? = null

    // —— 线路健康度：失败过的线路进冷却，短时间内不被优先尝试 ——
    private val lineCooldown = HashMap<String, Long>()
    private val lineFailCount = HashMap<String, Int>()

    // —— 清晰度择优：记录已判定为低清的线路，尽量停留在清晰度最高的可播线路 ——
    private val lowQualityUrls = mutableSetOf<String>()
    private var bestPlayableUrl: String? = null
    private var hqConfirmed = false
    private var qualitySwitchCount = 0

    private val mainHandler = Handler(Looper.getMainLooper())
    private var lastPosition = 0L
    private var lastProgressAt = 0L
    private var stallReported = false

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

    /** 直播缓冲：短起播、少囤积，宁可少缓存也不要在断流时卡很久 */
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
            onErrorMessage?.invoke("当前线路清晰度偏低（${h}P），已自动切换到更清晰的线路…")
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
        stallReported = false
    }

    fun retry() {
        playCurrentUrl()
    }

    /**
     * 看门狗：两种「假死」都主动换线
     * 1) 缓冲超过 12 秒还没出画面
     * 2) 已经 READY 但播放进度 6 秒不动（流断了、服务端不发数据，界面却还停在画面上）
     */
    private fun checkStall() {
        val p = player ?: return
        val ch = currentChannel ?: return
        val now = SystemClock.elapsedRealtime()
        when (p.playbackState) {
            Player.STATE_BUFFERING -> {
                if (now - lastProgressAt > BUFFER_TIMEOUT_MS) {
                    if (!stallReported) {
                        stallReported = true
                        onErrorMessage?.invoke("线路无响应，正在换一条线路…")
                    }
                    switchAwayFrom(ch, ch.currentUrl)
                }
            }
            Player.STATE_READY -> {
                val pos = p.currentPosition
                if (pos != lastPosition) {
                    lastPosition = pos
                    lastProgressAt = now
                    stallReported = false
                } else if (now - lastProgressAt > STALL_TIMEOUT_MS && !stallReported) {
                    stallReported = true
                    onErrorMessage?.invoke("画面卡住了，正在换一条线路…")
                    switchAwayFrom(ch, ch.currentUrl)
                }
            }
            else -> Unit
        }
    }

    private fun handlePlaybackError(error: PlaybackException) {
        val ch = currentChannel ?: return
        val url = ch.currentUrl
        val isFormatError = error.cause is UnrecognizedInputFormatException
        val fails = (lineFailCount[url] ?: 0) + 1
        lineFailCount[url] = fails

        if (isFormatError) {
            onErrorMessage?.invoke("直播流格式不支持，换线路…")
            switchAwayFrom(ch, url)
            return
        }

        // 首次失败：同一线路快速重试一次（多半是握手抖动 / 偶发 5xx）
        if (fails == 1) {
            onErrorMessage?.invoke("连接不稳，正在重试…")
            mainHandler.postDelayed({
                if (currentChannel === ch) playCurrentUrl()
            }, RETRY_DELAY_MS)
            return
        }
        switchAwayFrom(ch, url)
    }

    /**
     * 换到该频道的另一条线路。
     * 优先挑选不在冷却期的线路；整条频道都在冷却期（说明全部刚失败过），
     * 就清空冷却从头再试一遍——总比一直卡在同一条坏线路上强。
     */
    private fun switchAwayFrom(ch: Channel, failedUrl: String) {
        lineCooldown[failedUrl] = SystemClock.elapsedRealtime()
        val idx = pickNextLine(ch)
        if (idx == null) {
            onErrorMessage?.invoke("「${ch.name}」所有线路均无法播放")
            onChannelExhausted?.invoke(ch)
            return
        }
        ch.currentUrlIndex = idx
        hqConfirmed = false
        qualitySwitchCount = 0
        onErrorMessage?.invoke("线路故障，正在切换线路 ${idx + 1}/${ch.urls.size}…")
        playCurrentUrl()
    }

    private fun pickNextLine(ch: Channel): Int? {
        if (ch.urls.size <= 1) return null
        val now = SystemClock.elapsedRealtime()
        val start = ch.currentUrlIndex
        // 先找一条凉透（不在冷却期）的线路
        for (step in 1 until ch.urls.size) {
            val i = (start + step) % ch.urls.size
            val cooledAt = lineCooldown[ch.urls[i]] ?: 0L
            if (now - cooledAt > COOLDOWN_MS) return i
        }
        // 全都在冷却期：清空冷却，按顺序换下一条
        ch.urls.forEach { lineCooldown.remove(it) }
        lineFailCount.clear()
        return (start + 1) % ch.urls.size
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        currentChannel = null
    }

    private companion object {
        const val USER_AGENT = "WingTV/1.4.5 (Android; LivePlayer)"

        const val CONNECT_TIMEOUT_MS = 6_000
        const val READ_TIMEOUT_MS = 12_000
        const val RETRY_DELAY_MS = 400L

        const val MIN_BUFFER_MS = 8_000
        const val MAX_BUFFER_MS = 30_000
        const val BUFFER_FOR_PLAYBACK_MS = 1_200
        const val BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 1_500

        const val COOLDOWN_MS = 45_000L
        const val WATCHDOG_INTERVAL_MS = 3_000L
        const val BUFFER_TIMEOUT_MS = 12_000L
        const val STALL_TIMEOUT_MS = 6_000L
    }
}