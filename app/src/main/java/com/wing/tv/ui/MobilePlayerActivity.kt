package com.wing.tv.ui

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.GestureDetector
import android.view.MotionEvent
import android.view.View
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wing.tv.R
import com.wing.tv.Repo
import com.wing.tv.data.CctvChannels
import com.wing.tv.data.Channel
import com.wing.tv.player.PlayerController
import com.wing.tv.ui.adapter.ChannelAdapter

/**
 * 手机版播放界面 —— 触屏操作：
 *  - 左上角轻触：显示播放列表（顶部分类栏：全部/央视/卫视/收藏），自由选台
 *  - 右上角轻触：进入设置（直播源管理）；右上设置按钮默认隐身
 *  - 频道行右侧 ★ 点击收藏/取消收藏
 *  - 单击屏幕中间：呼出/隐藏频道列表
 *  - 单击屏幕左 1/3：上一个频道；右 1/3：下一个频道
 */
class MobilePlayerActivity : Activity() {

    private lateinit var controller: PlayerController
    private lateinit var channelList: RecyclerView
    private lateinit var adapter: ChannelAdapter
    private lateinit var osdView: TextView
    private lateinit var tipView: TextView
    private lateinit var loadingView: TextView
    private lateinit var panelContainer: View
    private val catViews = mutableListOf<TextView>()

    private val loadingHandler = Handler(Looper.getMainLooper())
    private var loadingRunnable: Runnable? = null

    private var currentIndex = 0

    /** 频道分类过滤：0=全部 1=央视 2=卫视 3=收藏 */
    private var categoryFilter = 0

    private val repo get() = Repo.repository

    private val gesture = object : GestureDetector.SimpleOnGestureListener() {
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean {
            togglePanel()
            return true
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 播放页保持屏幕常亮：观看直播时不触发系统自动休眠/锁屏
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveFullscreen()
        setContentView(R.layout.activity_mobile_player)

        val playerView = findViewById<androidx.media3.ui.PlayerView>(R.id.player_view)
        channelList = findViewById(R.id.channel_list)
        osdView = findViewById(R.id.osd_channel)
        tipView = findViewById(R.id.osd_tip)
        loadingView = findViewById(R.id.osd_loading)
        panelContainer = findViewById(R.id.panel_container)
        val leftZone = findViewById<View>(R.id.touch_left)
        val rightZone = findViewById<View>(R.id.touch_right)
        val topLeftZone = findViewById<View>(R.id.touch_top_left)
        val topRightZone = findViewById<View>(R.id.touch_top_right)

        controller = PlayerController(this)
        controller.attach(playerView)
        // 重新缓冲 1.2 秒以内不弹「加载中」：直播偶尔抖一下，别让进度圈抢戏
        controller.onStateChange = { buffering -> showLoading(buffering) }
        controller.onErrorMessage = { msg -> toast(msg) }
        controller.onChannelExhausted = { ch ->
            toast("「${ch.name}」所有线路不可用")
        }

        adapter = ChannelAdapter(
            onClick = { ch, _ ->
                currentIndex = repo.indexOfChannel(ch.name)
                playCurrent()
                panelContainer.visibility = View.GONE
            },
            onFavorite = { ch, _ ->
                val nowFav = repo.getPrefs().toggleFavorite(ch.name)
                toast(if (nowFav) "已收藏 ${ch.name}" else "已取消收藏 ${ch.name}")
                refreshList()
            }
        )
        channelList.layoutManager = LinearLayoutManager(this)
        channelList.adapter = adapter

        // 分类栏
        catViews += findViewById<TextView>(R.id.cat_all)
        catViews += findViewById<TextView>(R.id.cat_cctv)
        catViews += findViewById<TextView>(R.id.cat_sat)
        catViews += findViewById<TextView>(R.id.cat_fav)
        catViews.forEachIndexed { i, tv ->
            tv.setOnClickListener { setCategoryFilter(i) }
        }

        leftZone.setOnClickListener { switchChannel(-1) }
        rightZone.setOnClickListener { switchChannel(1) }
        // 左上角：显示播放列表，自由选台
        topLeftZone.setOnClickListener { showPanel() }
        // 右上角：进入设置
        topRightZone.setOnClickListener { startActivity(Intent(this, SettingsActivity::class.java)) }

        // 触摸手势：单击呼出/隐藏频道列表
        val detector = GestureDetector(this, gesture)
        playerView.setOnTouchListener { _, e ->
            detector.onTouchEvent(e)
            true
        }

        // 调试用：am start --es wing_channel "中央一台" 可直接指定频道
        intent?.getStringExtra("wing_channel")?.let { name ->
            val i = repo.indexOfChannel(name)
            if (i >= 0) currentIndex = i
        }

        repo.init {
            runOnUiThread {
                refreshList()
                if (repo.channels.isNotEmpty() && !controller.isPlaying) playCurrent()
            }
        }

        if (repo.channels.isNotEmpty()) {
            currentIndex = repo.indexOfChannel(repo.getPrefs().lastChannelName)
            playCurrent()
        } else {
            tipView.text = "正在获取直播源，请稍候…"
            tipView.visibility = View.VISIBLE
        }
    }

    private fun playCurrent() {
        val ch = repo.channels.getOrNull(currentIndex) ?: return
        repo.getPrefs().lastChannelName = ch.name
        controller.play(ch)
        osdView.text = "${currentIndex + 1}. ${ch.name}"
        osdView.visibility = View.VISIBLE
        osdView.postDelayed({ osdView.visibility = View.GONE }, 2500)
        refreshList()
    }

    /** 前后换台：delta = -1 上一个频道, +1 下一个频道（在当前分类内循环） */
    private fun switchChannel(delta: Int) {
        val list = filteredChannels()
        if (list.isEmpty()) return
        val idxInList = list.indexOfFirst { it.name == repo.channels.getOrNull(currentIndex)?.name }
        val base = if (idxInList >= 0) idxInList else 0
        val next = (base + delta + list.size) % list.size
        currentIndex = repo.indexOfChannel(list[next].name)
        playCurrent()
    }

    /** 当前分类过滤后的频道列表 */
    private fun filteredChannels(): List<Channel> = when (categoryFilter) {
        1 -> repo.channels.filter { it.category == CctvChannels.CATEGORY_CCTV }
        2 -> repo.channels.filter { it.category == CctvChannels.CATEGORY_SATELLITE }
        3 -> repo.channels.filter { repo.getPrefs().isFavorite(it.name) }
        else -> repo.channels
    }

    private fun setCategoryFilter(i: Int) {
        categoryFilter = i
        catViews.forEachIndexed { idx, tv ->
            tv.setTextColor(if (idx == i) 0xFF4D9FFF.toInt() else 0xFF9AA0A6.toInt())
        }
        refreshList()
    }

    private fun refreshList() {
        val filtered = filteredChannels()
        val pos = filtered.indexOfFirst { it.name == repo.channels.getOrNull(currentIndex)?.name }
        adapter.submitList(filtered, pos, repo.getPrefs().getFavorites())
    }

    /** 呼出/隐藏播放列表 */
    private fun togglePanel() {
        if (panelContainer.visibility == View.VISIBLE) {
            panelContainer.visibility = View.GONE
        } else {
            showPanel()
        }
    }

    /** 显示播放列表并定位到当前频道 */
    private fun showPanel() {
        panelContainer.visibility = View.VISIBLE
        setCategoryFilter(categoryFilter)
        val filtered = filteredChannels()
        val pos = filtered.indexOfFirst { it.name == repo.channels.getOrNull(currentIndex)?.name }
            .takeIf { it >= 0 } ?: 0
        (channelList.layoutManager as LinearLayoutManager)
            .scrollToPositionWithOffset(pos, 0)
    }

    private fun toast(msg: String) =
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    /** 缓冲超过 1.2 秒才显示「加载中」，短抖动不打扰 */
    private fun showLoading(buffering: Boolean) {
        loadingRunnable?.let { loadingHandler.removeCallbacks(it) }
        if (buffering) {
            val r = Runnable { loadingView.visibility = View.VISIBLE }
            loadingRunnable = r
            loadingHandler.postDelayed(r, 1_200)
        } else {
            loadingRunnable = null
            loadingView.visibility = View.GONE
        }
    }

    override fun onResume() {
        super.onResume()
        refreshList()
    }

    override fun onDestroy() {
        controller.release()
        loadingHandler.removeCallbacksAndMessages(null)
        repo.stopPeriodicAutoUpdate()
        super.onDestroy()
    }

    /** 沉浸式全屏：隐藏状态栏 / 导航栏，让播放画面真正铺满整屏 */
    private fun applyImmersiveFullscreen() {
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let {
                it.hide(android.view.WindowInsets.Type.systemBars())
                it.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                )
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) applyImmersiveFullscreen()
    }

}
