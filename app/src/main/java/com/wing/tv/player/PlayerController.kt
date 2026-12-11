package com.wing.tv.player

import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.UnrecognizedInputFormatException
import androidx.media3.ui.PlayerView
import com.wing.tv.data.Channel

/**
 * ExoPlayer 播放封装。
 *
 * 1.4.7 的原则：**少插手**。
 * 1.4.4 之所以「大部分台都能看」，是因为它几乎什么都不管：
 * 默认缓冲水位（50s）、默认错误重试（3 次退避）、没有看门狗。
 * IPTV 这种源启动慢、抖动多，管得越细越容易把本来能看的台掐死。
 *
 * 所以这一版只保留两件真正有用的事：
 * 1) 允许 http→https 跨协议跳转（大量源 302 到 https，默认会被拒绝，表现就是永远"连接中"）
 * 2) 读取超时放宽到 20 秒（原来 8 秒，慢源还没来得及吐切片就超时了）
 *
 * 其余全部回到默认：
 * - 不动缓冲水位（默认 50s，够扛住 IPTV 的一次抖动）
 * - 不替换错误处理策略（默认每段重试 3 次）
 * - 不加看门狗（不再因为"缓冲久"主动换线）
 * - 不再弹任何后台提示，换线、重连全在后台完成
 *
 * 换线只在真的报错时发生，顺序简单：同线重连一次 → 下一条线 → 一圈都不通就停几秒重来。
 */
class PlayerController(private val context: Context) {

    var onChannelExhausted: ((Channel) -> Unit)? = null
    var onStateChange: ((Boolean) -> Unit)? = null // true=缓冲中（仅切台初期使用）
    var onErrorMessage: ((String) -> Unit)? = null

    private var player: ExoPlayer? = null
    private var currentChannel: Channel? = null

    /** 频道名 → 上次真正播出画面的线路 */
    private var lastGoodUrl: String? = null
    private var lastGoodChannel: String? = null

    /** 本轮已经失败过的线路，避免一圈里反复撞同一堵墙 */
    private val failedInCycle = HashSet<String>()
    /** 每条线路在本轮里的重连次数 */
    private val sameLineRetry = HashMap<String, Int>()

    // —— 清晰度择优（只在刚切台的前 15 秒做，播到一半不折腾） ——
    private val lowQualityUrls = mutableSetOf<String>()
    private var bestPlayableUrl: String? = null
    private var hqConfirmed = false
    private var qualitySwitchCount = 0
    private var tunedAt = 0L

    private val mainHandler = Handler(Looper.getMainLooper())

    /** 连续多久一点画面都没出（一圈线路都不通的次数），到阈值才通知上层 */
    private var cycleCount = 0

    val isPlaying: Boolean get() = player?.isPlaying == true

    fun attach(playerView: PlayerView) {
        // 锁定 16:9 完整显示：IPTV 流常带错误的宽高比标记（被当成 4:3 会显示成窄条，
        // 铺满模式又会放大裁切+变糊），这里强制按 16:9 适配屏幕，画面完整、不变形
        playerView.resizeMode = androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
        for (i in 0 until playerView.childCount) {
            val child = playerView.getChildAt(i)
            if (child is androidx.media3.ui.AspectRatioFrameLayout) {
                child.setAspectRatio(16f / 9f)
                break
            }
        }
        playerView.player = obtainPlayer()
    }

    private fun obtainPlayer(): ExoPlayer =
        player ?: ExoPlayer.Builder(context)
            .setMediaSourceFactory(buildMediaSourceFactory())
            .build()
            .also { exo ->
                player = exo
                exo.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        // 只有切台初期的缓冲才通知界面；观看中途的重新缓冲不打扰用户
                        val buffering = playbackState == Player.STATE_BUFFERING
                        if (!buffering) {
                            onStateChange?.invoke(false)
                        } else if (SystemClock.elapsedRealtime() - tunedAt < INITIAL_UI_WINDOW_MS) {
                            onStateChange?.invoke(true)
                        }
                        if (playbackState == Player.STATE_READY) {
                            // 真正出画面了：这条线路记下来，本轮失败统计清零
                            lastGoodUrl = currentChannel?.currentUrl
                            lastGoodChannel = currentChannel?.name
                            failedInCycle.clear()
                            sameLineRetry.clear()
                            cycleCount = 0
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

    /**
     * 只改两处：允许跨协议跳转、放宽读取超时。
     * UA 保持 ExoPlayer 默认——自定义 UA 反而会被一部分 IPTV 服务器拒绝。
     */
    private fun buildMediaSourceFactory(): DefaultMediaSourceFactory {
        val http = DefaultHttpDataSource.Factory()
            .setAllowCrossProtocolRedirects(true)
            .setConnectTimeoutMs(CONNECT_TIMEOUT_MS)
            .setReadTimeoutMs(READ_TIMEOUT_MS)
        return DefaultMediaSourceFactory(http)
    }

    fun play(channel: Channel) {
        currentChannel = channel
        tunedAt = SystemClock.elapsedRealtime()
        lowQualityUrls.clear()
        bestPlayableUrl = null
        hqConfirmed = false
        qualitySwitchCount = 0
        failedInCycle.clear()
        sameLineRetry.clear()
        playCurrentUrl()
    }

    /**
     * 清晰度择优：只在刚切台的前 15 秒判断。线路低于 720p 时试下一路，
     * 试两次还不行就回到第一条能播的——保证有画面，别为了清晰度把台切崩。
     */
    private fun checkQuality(videoSize: VideoSize) {
        val ch = currentChannel ?: return
        val url = ch.currentUrl
        val h = videoSize.height
        if (h <= 0) return
        if (SystemClock.elapsedRealtime() - tunedAt > QUALITY_WINDOW_MS) return
        if (bestPlayableUrl == null) bestPlayableUrl = url
        if (h >= 720) { hqConfirmed = true; return }
        if (hqConfirmed) return
        lowQualityUrls.add(url)
        if (qualitySwitchCount >= 2) { restoreBest(ch); return }
        val idx = ch.urls.indexOfFirst { it !in lowQualityUrls && it !in failedInCycle }
        if (idx >= 0 && ch.urls[idx] != url) {
            qualitySwitchCount++
            ch.currentUrlIndex = idx
            playCurrentUrl()
        } else {
            restoreBest(ch)
        }
    }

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
    }

    fun retry() {
        playCurrentUrl()
    }

    private fun handlePlaybackError(error: PlaybackException) {
        val ch = currentChannel ?: return
        val url = ch.currentUrl

        // 格式不对，同一条线重连也没用
        if (error.cause is UnrecognizedInputFormatException) {
            nextLine(ch, url)
            return
        }

        val retried = (sameLineRetry[url] ?: 0) + 1
        sameLineRetry[url] = retried
        if (retried <= MAX_SAME_LINE_RETRY) {
            // 同一线路先自己救一次，间隔 1 秒（很多源只是抖了一下）
            mainHandler.postDelayed({
                if (currentChannel === ch && ch.currentUrl == url) playCurrentUrl()
            }, 1_000L)
            return
        }

        nextLine(ch, url)
    }

    /**
     * 换下一条线路。
     * - 优先回到「上次真正出过画面」的线路（如果它不是刚失败的那条）
     * - 一圈线路都失败过：停 5 秒，从上次能看的那条重新开始，不打扰用户
     */
    private fun nextLine(ch: Channel, failedUrl: String) {
        failedInCycle.add(failedUrl)
        sameLineRetry.remove(failedUrl)

        if (ch.urls.size <= 1) {
            scheduleRestart(ch, failedUrl)
            return
        }

        if (failedInCycle.size >= ch.urls.size) {
            // 一圈都不通，歇 5 秒整体重来（而不是判定这个台死了）
            scheduleRestart(ch, failedUrl)
            return
        }

        val good = lastGoodUrl
        if (good != null && good != failedUrl && good !in failedInCycle && lastGoodChannel == ch.name) {
            val i = ch.urls.indexOf(good)
            if (i >= 0) {
                ch.currentUrlIndex = i
                playCurrentUrl()
                return
            }
        }

        for (step in 1..ch.urls.size) {
            val i = (ch.currentUrlIndex + step) % ch.urls.size
            if (ch.urls[i] !in failedInCycle) {
                ch.currentUrlIndex = i
                playCurrentUrl()
                return
            }
        }
        scheduleRestart(ch, failedUrl)
    }

    /** 停几秒整体重来，界面无感；连续三轮一点画面都没有才通知上层 */
    private fun scheduleRestart(ch: Channel, failedUrl: String) {
        val back = if (lastGoodChannel == ch.name) lastGoodUrl else null
        cycleCount++
        mainHandler.postDelayed({
            if (currentChannel !== ch) return@postDelayed
            failedInCycle.clear()
            sameLineRetry.clear()
            val i = if (back != null) ch.urls.indexOf(back) else -1
            if (i >= 0) ch.currentUrlIndex = i
            playCurrentUrl()
            // 试了三轮（约 20 秒）仍然一点画面都没有，才把「这台真的不通」交给上层
            if (cycleCount >= 3) {
                cycleCount = 0
                onChannelExhausted?.invoke(ch)
            }
        }, RESTART_DELAY_MS)
    }

    fun release() {
        mainHandler.removeCallbacksAndMessages(null)
        player?.release()
        player = null
        currentChannel = null
    }

    private companion object {
        const val CONNECT_TIMEOUT_MS = 10_000
        const val READ_TIMEOUT_MS = 20_000

        const val MAX_SAME_LINE_RETRY = 1      // 同线只重连一次
        const val RESTART_DELAY_MS = 5_000L    // 一圈都不通时歇 5 秒重来
        const val INITIAL_UI_WINDOW_MS = 6_000L
        const val QUALITY_WINDOW_MS = 15_000L
    }
}