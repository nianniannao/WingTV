package com.wing.tv.ui

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.wing.tv.R
import com.wing.tv.Repo
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * 设置页（TV 遥控器与手机触屏均可用）：
 *  1. 开机启动开关
 *  2. 从本地文件导入直播源（M3U / TXT）
 *  3. 订阅直播源管理：启用/禁用、删除、新增（M3U 地址）
 *  4. 自定义频道管理：手动增删频道
 *  5. 自动更新周期：启动更新 / 1 / 6 / 12 / 24 小时
 *  6. 立即更新
 */
class SettingsActivity : Activity() {

    private lateinit var sourceAdapter: SourceAdapter
    private lateinit var customAdapter: CustomAdapter
    private lateinit var summaryView: TextView
    private val repo get() = Repo.repository
    private val importFileRequest = 2001

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)

        summaryView = findViewById(R.id.update_summary)
        val sourceList = findViewById<RecyclerView>(R.id.source_list)
        val customList = findViewById<RecyclerView>(R.id.custom_list)

        sourceAdapter = SourceAdapter(
            onToggle = { pos ->
                val sources = repo.getPrefs().getSources()
                sources[pos].enabled = !sources[pos].enabled
                repo.getPrefs().saveSources(sources)
                sourceAdapter.submit(sources)
            },
            onDelete = { pos ->
                val sources = repo.getPrefs().getSources()
                sources.removeAt(pos)
                repo.getPrefs().saveSources(sources)
                sourceAdapter.submit(sources)
            }
        )
        sourceList.layoutManager = LinearLayoutManager(this)
        sourceList.adapter = sourceAdapter
        sourceAdapter.submit(repo.getPrefs().getSources())

        customAdapter = CustomAdapter(
            onDelete = { pos ->
                val list = repo.getPrefs().getCustomChannels()
                list.removeAt(pos)
                repo.getPrefs().saveCustomChannels(list)
                customAdapter.submit(list)
                refreshChannels()
            }
        )
        customList.layoutManager = LinearLayoutManager(this)
        customList.adapter = customAdapter
        customAdapter.submit(repo.getPrefs().getCustomChannels())

        findViewById<View>(R.id.btn_add_source).setOnClickListener { showAddSourceDialog() }
        findViewById<View>(R.id.btn_add_channel).setOnClickListener { showAddChannelDialog() }
        findViewById<View>(R.id.btn_update_now).setOnClickListener { updateNow() }
        findViewById<View>(R.id.btn_interval).setOnClickListener { showIntervalDialog() }
        findViewById<View>(R.id.btn_reset).setOnClickListener { resetSources() }
        findViewById<View>(R.id.btn_builtin_toggle).setOnClickListener { toggleBuiltin() }
        findViewById<View>(R.id.btn_boot_toggle).setOnClickListener { toggleBootStart() }
        findViewById<View>(R.id.btn_import_file).setOnClickListener { pickLocalFile() }
        refreshBuiltinToggleText()
        refreshBootToggleText()
    }

    private fun toggleBootStart() {
        val prefs = repo.getPrefs()
        prefs.bootStart = !prefs.bootStart
        refreshBootToggleText()
        toast("开机启动已" + if (prefs.bootStart) "开启" else "关闭")
    }

    private fun refreshBootToggleText() {
        findViewById<TextView>(R.id.btn_boot_toggle).text =
            "开机启动：" + if (repo.getPrefs().bootStart) "开" else "关"
    }

    /** 从本地文件导入直播源（系统文件选择器，无需额外存储权限） */
    private fun pickLocalFile() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
            addCategory(Intent.CATEGORY_OPENABLE)
            type = "*/*"
            putExtra(
                Intent.EXTRA_MIME_TYPES,
                arrayOf(
                    "application/x-mpegURL",
                    "application/vnd.apple.mpegurl",
                    "text/plain",
                    "text/x-m3u8",
                    "application/json",
                    "audio/x-mpegurl"
                )
            )
        }
        try {
            startActivityForResult(intent, importFileRequest)
        } catch (e: Exception) {
            // 部分精简系统没有文件选择器
            toast("无法打开文件选择器")
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != importFileRequest || resultCode != Activity.RESULT_OK || data?.data == null) return
        val uri: Uri = data.data!!
        try {
            val displayName = queryFileName(uri) ?: "本地直播源.m3u"
            val content = contentResolver.openInputStream(uri)?.use { it.readBytes() }
                ?: throw RuntimeException("无法读取文件")
            // 保存到应用私有目录，作为本地订阅源
            val dir = File(filesDir, "imported").apply { mkdirs() }
            val ts = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.CHINA).format(Date())
            val safeName = displayName.replace(Regex("[^\\w.\\-\\u4e00-\\u9fa5]"), "_")
            val file = File(dir, "$ts-$safeName")
            file.writeBytes(content)

            val sources = repo.getPrefs().getSources()
            val exists = sources.any { it.url == "file://${file.absolutePath}" }
            if (!exists) {
                sources.add(com.wing.tv.data.Source("本地文件:${displayName.take(18)}", "file://${file.absolutePath}"))
                repo.getPrefs().saveSources(sources)
            }
            sourceAdapter.submit(repo.getPrefs().getSources())
            toast("已导入 ${displayName}，正在解析…")
            updateNow()
        } catch (e: Exception) {
            toast("导入失败：${e.message}")
        }
    }

    private fun queryFileName(uri: Uri): String? =
        contentResolver.query(uri, null, null, null, null)?.use { c ->
            val idx = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
            if (idx >= 0 && c.moveToFirst()) c.getString(idx) else null
        }

    private fun toggleBuiltin() {
        val prefs = repo.getPrefs()
        prefs.showBuiltinCctv = !prefs.showBuiltinCctv
        refreshBuiltinToggleText()
        refreshChannels()
    }

    private fun refreshBuiltinToggleText() {
        findViewById<TextView>(R.id.btn_builtin_toggle).text =
            "央视内置频道：" + if (repo.getPrefs().showBuiltinCctv) "开" else "关"
    }

    private fun refreshChannels() {
        repo.refreshAllSources { _, _ ->
            runOnUiThread { toast("频道列表已刷新") }
        }
    }

    private fun updateNow() {
        summaryView.text = "正在更新直播源…"
        repo.refreshAllSources { ok, msg ->
            runOnUiThread {
                summaryView.text = msg
                toast(if (ok) "更新成功" else "更新失败")
                sourceAdapter.submit(repo.getPrefs().getSources())
            }
        }
    }

    private fun showAddSourceDialog() {
        val input = EditText(this).apply { hint = "输入 M3U 订阅地址 (http...)" }
        AlertDialog.Builder(this)
            .setTitle("新增订阅直播源")
            .setView(input)
            .setPositiveButton("确定") { _, _ ->
                val url = input.text.toString().trim()
                if (url.startsWith("http")) {
                    val sources = repo.getPrefs().getSources()
                    sources.add(
                        com.wing.tv.data.Source(
                            "自定义源-${sources.size + 1}", url
                        )
                    )
                    repo.getPrefs().saveSources(sources)
                    sourceAdapter.submit(sources)
                    updateNow()
                } else toast("请输入有效的 http 地址")
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showAddChannelDialog() {
        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 24, 48, 0)
        }
        val nameInput = EditText(this).apply { hint = "频道名称，如 CCTV-1" }
        val urlInput = EditText(this).apply { hint = "直播流地址 http://...m3u8" }
        container.addView(nameInput)
        container.addView(urlInput)
        AlertDialog.Builder(this)
            .setTitle("新增自定义频道")
            .setView(container)
            .setPositiveButton("确定") { _, _ ->
                val name = nameInput.text.toString().trim()
                val url = urlInput.text.toString().trim()
                if (name.isNotEmpty() && url.startsWith("http")) {
                    val list = repo.getPrefs().getCustomChannels()
                    list.add(name to url)
                    repo.getPrefs().saveCustomChannels(list)
                    customAdapter.submit(list)
                    refreshChannels()
                } else toast("频道名或地址无效")
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun showIntervalDialog() {
        val options = arrayOf("启动时更新", "每 1 小时", "每 6 小时（默认）", "每 12 小时", "每 24 小时")
        val values = intArrayOf(0, 1, 6, 12, 24)
        val cur = values.indexOf(repo.getPrefs().updateIntervalHours).coerceAtLeast(0)
        AlertDialog.Builder(this)
            .setTitle("直播源自动更新周期")
            .setSingleChoiceItems(options, cur) { d, which ->
                repo.getPrefs().updateIntervalHours = values[which]
                toast("已设置为：${options[which]}")
                d.dismiss()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun resetSources() {
        AlertDialog.Builder(this)
            .setTitle("恢复默认直播源")
            .setMessage("将删除所有自定义订阅源，恢复内置默认源。")
            .setPositiveButton("确定") { _, _ ->
                repo.getPrefs().saveSources(com.wing.tv.data.SourcePrefs.DEFAULT_SOURCES)
                sourceAdapter.submit(repo.getPrefs().getSources())
                updateNow()
            }
            .setNegativeButton("取消", null)
            .show()
    }

    private fun toast(msg: String) = Toast.makeText(this, msg, Toast.LENGTH_SHORT).show()

    // ---------- 适配器 ----------
    class SourceAdapter(
        val onToggle: (Int) -> Unit,
        val onDelete: (Int) -> Unit
    ) : RecyclerView.Adapter<SourceAdapter.VH>() {

        private var items: List<com.wing.tv.data.Source> = emptyList()
        fun submit(list: List<com.wing.tv.data.Source>) {
            items = list; notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.item_name)
            val desc: TextView = v.findViewById(R.id.item_desc)
            val action: TextView = v.findViewById(R.id.item_action)
            val delete: TextView = v.findViewById(R.id.item_delete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_source, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            val s = items[position]
            holder.name.text = s.name
            holder.desc.text = "${s.url}\n状态: ${if (s.enabled) "已启用" else "已禁用"} · ${s.channelCount} 频道 · ${s.lastUpdate.ifEmpty { "未更新" }}"
            holder.action.text = if (s.enabled) "禁用" else "启用"
            holder.action.setOnClickListener { onToggle(position) }
            holder.delete.setOnClickListener { onDelete(position) }
        }

        override fun getItemCount() = items.size
    }

    class CustomAdapter(val onDelete: (Int) -> Unit) : RecyclerView.Adapter<CustomAdapter.VH>() {

        private var items: List<Pair<String, String>> = emptyList()
        fun submit(list: List<Pair<String, String>>) {
            items = list; notifyDataSetChanged()
        }

        class VH(v: View) : RecyclerView.ViewHolder(v) {
            val name: TextView = v.findViewById(R.id.item_name)
            val desc: TextView = v.findViewById(R.id.item_desc)
            val delete: TextView = v.findViewById(R.id.item_delete)
        }

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
            VH(LayoutInflater.from(parent.context).inflate(R.layout.item_custom_channel, parent, false))

        override fun onBindViewHolder(holder: VH, position: Int) {
            holder.name.text = items[position].first
            holder.desc.text = items[position].second
            holder.delete.setOnClickListener { onDelete(position) }
        }

        override fun getItemCount() = items.size
    }
}
