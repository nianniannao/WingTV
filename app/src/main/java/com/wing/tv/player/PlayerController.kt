package com.wing.tv.player

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import android.util.Log
import androidx.media3.common.PlaybackException
import androidx.media3.common.Tracks
import androidx.media3.common.Player
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.wing.tv.data.Channel
import com.wing.tv.player.mp2.WingRenderersFactory

/**
 * ExoPlayer 播放封装 —— 回到 1.4.4 原版逻辑。
 *
 * 前面几版试过的所有「聪明」的东西（看门狗、自定义缓冲水位、自定义错误重试、
 * 清晰度择优自动换线、激进换线）全部作废。原因很简单：它们都在 ExoPlayer
 * 之外抢方向盘，结果比播放器自己处理还差。
 *
 * 这一版只做三件事：
 * 1) 用 ExoPlayer 默认配置播放（默认缓冲、默认重试、默认超时）；
 * 2) 允许 http→https 跨协议跳转——部分源 302 到 https，默认会被直接拒绝，
 *    表现就是永远「连接中」，这一步纯收益、不改变播放策略；
 * 3) 真报错了按 1.4.4 的老办法：换下一条线路；换不出去就原地重试两次；
 *    全程静默，界面上只在「这一路还没出过画面」时显示加载中。
 */
class PlayerController(private val context: Context) {

    var onChannelExhausted: ((Channel) -> Unit)? = null
    var onStateChange: ((Boolean) -> Unit)? = null // true=缓冲中
    var onErrorMessage: ((String) -> Unit)? = null

    private var player: ExoPlayer? = null
    private var currentChannel: Channel? = null
    private var failCount = 0
    private var firstFrameShown = false

    val isPlaying: Boolean get() = player?.isPlaying == true

    fun attach(playerView: PlayerView) {
        // 锁定 16:9 完整显示：IPTV 流常带错误的宽高比标记（被当成 4:3 会显示成窄条），
        // 这里强制按 16:9 适配屏幕，画面完整、不变形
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
            // 系统里没有能用的 mp2 解码器（有画面没声音的频道就是它），
            // 这里把自带的 mp2 软解插到系统音频解码器前面，只接管 audio/mpeg-L2
            .setRenderersFactory(WingRenderersFactory(context))
            .setMediaSourceFactory(
                DefaultMediaSourceFactory(
                    DefaultHttpDataSource.Factory()
                        .setAllowCrossProtocolRedirects(true)
                        // 部分源（咪咕转发）按 UA 校验，不认可就直接 404
                        .setUserAgent(USER_AGENT)
                )
            )
            .build()
            .also { exo ->
                player = exo
                exo.addListener(object : Player.Listener {
                    override fun onPlaybackStateChanged(playbackState: Int) {
                        if (playbackState == Player.STATE_READY) firstFrameShown = true
                        // 出过画面之后就不再往画面上盖「加载中」，抖动让它自己缓过来
                        onStateChange?.invoke(
                            playbackState == Player.STATE_BUFFERING && !firstFrameShown
                        )
                    }

                    override fun onTracksChanged(tracks: Tracks) {
                        val a = tracks.groups.flatMap { g ->
                            (0 until g.length).map { i -> g.getTrackFormat(i) }
                        }.firstOrNull { f -> f.sampleMimeType?.startsWith("audio/") == true }
                        Log.i(TAG, "音轨：" + (a?.sampleMimeType ?: "无") +
                                " ${a?.sampleRate ?: 0}Hz ${a?.channelCount ?: 0}ch")
                    }

                    override fun onPlayerError(error: PlaybackException) {
                        Log.w(TAG, "播放出错：" + error.errorCodeName + " " + (error.cause?.message ?: ""))
                        handlePlaybackError(error)
                    }
                })
            }

    fun play(channel: Channel) {
        currentChannel = channel
        failCount = 0
        firstFrameShown = false
        playCurrentUrl()
    }

    private fun playCurrentUrl() {
        val ch = currentChannel ?: return
        val url = ch.currentUrl
        if (url.isEmpty()) return
        Log.i(TAG, "播放 ${ch.name} → $url")
        player?.let {
            it.setMediaItem(
                MediaItem.Builder()
                    .setUri(Uri.parse(url))
                    // 关键：有的源地址不带 .m3u8 后缀（例如 live.php?id=xxx，302 之后才是播放列表），
                    // 播放器只能靠后缀猜容器类型，猜不到就按「普通文件」去解，直接抛
                    // UnrecognizedInputFormatException，然后被当成故障换到下一条没有声音的线路。
                    // 这里显式声明为 HLS。
                    .setMimeType(mimeOf(url))
                    .build()
            )
            it.prepare()
            it.playWhenReady = true
        }
    }

    fun retry() {
        playCurrentUrl()
    }

    /** 1.4.4 的原始处理：换线 → 不行原地重试两次 → 交给上层。全程静默。 */
    private fun handlePlaybackError(error: PlaybackException) {
        val ch = currentChannel ?: return
        failCount++
        if (ch.switchToNextUrl()) {
            firstFrameShown = false
            playCurrentUrl()
        } else if (failCount <= 2) {
            firstFrameShown = false
            player?.seekToDefaultPosition()
            playCurrentUrl()
        } else {
            onChannelExhausted?.invoke(ch)
        }
    }

    private companion object {
        const val TAG = "WingTV"
        const val USER_AGENT = "AptvPlayer-UA"

        /** 按地址判断容器类型，直播源默认按 HLS 处理。 */
        fun mimeOf(url: String): String = when {
            url.contains(".mp4", true) || url.contains(".flv", true) -> MimeTypes.APPLICATION_MP4
            else -> MimeTypes.APPLICATION_M3U8
        }
    }

    fun release() {
        player?.release()
        player = null
        currentChannel = null
    }
}