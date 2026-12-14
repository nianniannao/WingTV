package com.wing.tv.ui

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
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
 * 电视版播放界面 —— 完整遥控器支持：
 *  - 上/下方向键：前/后换台（在当前分类内循环）
 *  - 确认键(OK)：打开/关闭频道列表
 *  - 频道列表：顶部分类栏（全部/央视/卫视/收藏，左右键切换），每行右侧 ★ 可收藏
 *  - 菜单键 或 长按OK：打开设置（直播源管理）
 *  - 数字键：直接输入频道号选台（1.5 秒自动确认）
 *  - 返回键：关闭浮层 / 退出
 *  - 触摸/鼠标：左上角轻触打开播放列表选台，右上角轻触打开设置
 */
class TvPlayerActivity : Activity() {

    private lateinit var playerViewMedia3: androidx.media3.ui.PlayerView
    private lateinit var controller: PlayerController
    private lateinit var channelList: RecyclerView
    private lateinit var channelPanel: View
    private lateinit var adapter: ChannelAdapter
    private lateinit var osdView: TextView
    private lateinit var tipView: TextView
    private lateinit var loadingView: TextView
    private val catViews = mutableListOf<TextView>()

    private var panelVisible = false
    private var currentIndex = 0
    private var digitBuffer = StringBuilder()
    private val handler = Handler(Looper.getMainLooper())
    private val loadingHandler = Handler(Looper.getMainLooper())
    private var loadingRunnable: Runnable? = null
    private var osdRunnable: Runnable? = null

    /** 频道分类过滤：0=全部 1=央视 2=卫视 3=收藏 */
    private var categoryFilter = 0

    private val repo get() = Repo.repository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // 播放页保持屏幕常亮：观看直播时不触发系统自动休眠/锁屏
        window.addFlags(android.view.WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        applyImmersiveFullscreen()
        setContentView(R.layout.activity_tv_player)

        playerViewMedia3 = findViewById(R.id.player_view)
        channelList = findViewById(R.id.channel_list)
        channelPanel = findViewById(R.id.channel_panel)
        osdView = findViewById(R.id.osd_channel)
        tipView = findViewById(R.id.osd_tip)
        loadingView = findViewById(R.id.osd_loading)

        controller = PlayerController(this)
        controller.attach(playerViewMedia3)
        // 重新缓冲 1.2 秒以内不弹「加载中」：直播偶尔抖一下，别让进度圈抢戏
        controller.onStateChange = { buffering -> showLoading(buffering) }
        controller.onErrorMessage = { msg ->
            tipView.text = msg
            tipView.visibility = View.VISIBLE
            scheduleHide(tipView, 3000)
        }
        controller.onChannelExhausted = { ch ->
            // 当前频道线路全部失败，10 秒后自动尝试下一频道
            handler.postDelayed({
                if (!isFinishing) switchChannel(1)
            }, 10_000)
            Toast.makeText(this, "「${ch.name}」暂不可用，稍后自动换台", Toast.LENGTH_LONG).show()
        }

        adapter = ChannelAdapter(
            onClick = { ch, _ ->
                currentIndex = repo.indexOfChannel(ch.name)
                playCurrent()
                togglePanel(false)
            },
            onFavorite = { ch, _ ->
                val nowFav = repo.getPrefs().toggleFavorite(ch.name)
                Toast.makeText(this, if (nowFav) "已收藏 ${ch.name}" else "已取消收藏 ${ch.name}", Toast.LENGTH_SHORT).show()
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
            tv.setOnFocusChangeListener { _, has ->
                tv.setTextColor(if (has) 0xFFFFFFFF.toInt() else if (i == categoryFilter) 0xFF4D9FFF.toInt() else 0xFF9AA0A6.toInt())
            }
        }

        // 角触摸区（鼠标/空中鼠标）：左上角=播放列表，右上角=设置
        findViewById<View>(R.id.touch_top_left).setOnClickListener { togglePanel(true) }
        findViewById<View>(R.id.touch_top_right).setOnClickListener { openSettings() }

        // 启动即自动更新直播源（若到期）
        repo.init {
            runOnUiThread {
                if (panelVisible) refreshList()
                if (channelCount() > 0 && !controller.isPlaying) playCurrent()
            }
        }

        // 先用缓存频道立即开播
        if (channelCount() > 0) {
            currentIndex = repo.indexOfChannel(repo.getPrefs().lastChannelName)
            playCurrent()
        } else {
            tipView.text = "正在获取直播源，请稍候…"
            tipView.visibility = View.VISIBLE
        }

        showHint()
    }

    private fun channelCount() = repo.channels.size

    /** 播放全量列表中第 index 个频道 */
    private fun playCurrent() {
        val ch = repo.channels.getOrNull(currentIndex) ?: return
        repo.getPrefs().lastChannelName = ch.name
        controller.play(ch)
        showOsd("${currentIndex + 1}. ${ch.name}")
        if (panelVisible) refreshList()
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

    // ---------- 遥控器按键处理 ----------
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_UP -> {
                if (panelVisible) return channelList.focusSearch(View.FOCUS_UP)?.requestFocus() ?: super.onKeyDown(keyCode, event)
                switchChannel(-1); return true
            }
            KeyEvent.KEYCODE_DPAD_DOWN -> {
                if (panelVisible) return super.onKeyDown(keyCode, event)
                switchChannel(1); return true
            }
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> {
                if (panelVisible) {
                    val focused = currentFocus
                    if (focused != null && focused.id in catViews.map { it.id }) {
                        // 焦点在分类栏：左右切换分类
                        val idx = catViews.indexOfFirst { it.id == focused.id }
                        val dir = if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1
                        val next = (idx + dir + catViews.size) % catViews.size
                        catViews[next].requestFocus()
                        setCategoryFilter(next)
                        return true
                    }
                }
                return super.onKeyDown(keyCode, event)
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                togglePanel(!panelVisible); return true
            }
            KeyEvent.KEYCODE_MENU, KeyEvent.KEYCODE_SETTINGS -> {
                openSettings(); return true
            }
            KeyEvent.KEYCODE_BACK -> {
                if (panelVisible) { togglePanel(false); return true }
                return super.onKeyDown(keyCode, event)
            }
            in KeyEvent.KEYCODE_0..KeyEvent.KEYCODE_9 -> {
                appendDigit(keyCode - KeyEvent.KEYCODE_0); return true
            }
            KeyEvent.KEYCODE_CHANNEL_UP -> { switchChannel(-1); return true }
            KeyEvent.KEYCODE_CHANNEL_DOWN -> { switchChannel(1); return true }
        }
        return super.onKeyDown(keyCode, event)
    }

    /** 数字选台：连续输入，1.5 秒无输入自动确认 */
    private fun appendDigit(d: Int) {
        digitBuffer.append(d)
        showOsd(digitBuffer.toString())
        handler.removeCallbacks(confirmDigitRunnable)
        handler.postDelayed(confirmDigitRunnable, 1500)
    }

    private val confirmDigitRunnable = Runnable {
        val num = digitBuffer.toString().toIntOrNull()
        digitBuffer.clear()
        if (num != null && num in 1..channelCount()) {
            currentIndex = num - 1
            playCurrent()
        } else if (num != null) {
            showOsd("无此频道: $num")
        }
    }

    // ---------- 频道列表面板 ----------
    private fun togglePanel(show: Boolean) {
        panelVisible = show
        channelPanel.visibility = if (show) View.VISIBLE else View.GONE
        if (show) {
            setCategoryFilter(categoryFilter)
            channelList.requestFocus()
            val filtered = filteredChannels()
            val pos = filtered.indexOfFirst { it.name == repo.channels.getOrNull(currentIndex)?.name }
                .takeIf { it >= 0 } ?: 0
            (channelList.layoutManager as LinearLayoutManager)
                .scrollToPositionWithOffset(pos, channelList.height / 2)
        }
    }

    private fun refreshList() {
        val filtered = filteredChannels()
        val pos = filtered.indexOfFirst { it.name == repo.channels.getOrNull(currentIndex)?.name }
        adapter.submitList(filtered, pos, repo.getPrefs().getFavorites())
    }

    private fun openSettings() {
        startActivity(Intent(this, SettingsActivity::class.java))
    }

    // ---------- OSD ----------
    private fun showOsd(text: String) {
        osdView.text = text
        osdView.visibility = View.VISIBLE
        osdRunnable?.let { handler.removeCallbacks(it) }
        osdRunnable = Runnable { osdView.visibility = View.GONE }
        handler.postDelayed(osdRunnable!!, 2500)
    }

    private fun scheduleHide(v: View, delay: Long) {
        handler.postDelayed({ v.visibility = View.GONE }, delay)
    }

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

    private fun showHint() {
        tipView.text = "↑↓换台 · OK频道列表(分类/收藏) · 菜单键设置 · 数字键选台"
        tipView.visibility = View.VISIBLE
        scheduleHide(tipView, 6000)
    }

    override fun onResume() {
        super.onResume()
        // 从设置页返回后可能已更新直播源
        if (channelCount() > 0 && !controller.isPlaying) playCurrent()
        if (panelVisible) refreshList()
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
