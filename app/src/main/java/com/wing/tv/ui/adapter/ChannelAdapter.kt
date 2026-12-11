package com.wing.tv.ui.adapter

import android.graphics.Color
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.wing.tv.R
import com.wing.tv.data.Channel

/**
 * 频道列表适配器（TV / 手机共用）：
 * - 每行显示序号 + 名称 + 分类 + 收藏按钮（★/☆）
 * - TV 遥控器：方向键聚焦行，OK 播放；右键聚焦 ★，OK 收藏/取消收藏
 * - 手机触屏：点击行播放，点击 ★ 收藏/取消收藏
 */
class ChannelAdapter(
    private val onClick: (Channel, Int) -> Unit,
    private val onFavorite: (Channel, Int) -> Unit
) : RecyclerView.Adapter<ChannelAdapter.VH>() {

    private var items: List<Channel> = emptyList()
    private var currentIndex = -1
    private var favorites: Set<String> = emptySet()

    /** list 应为按分类过滤后的列表；current 为过滤后列表中的当前频道下标（-1 表示无） */
    fun submitList(list: List<Channel>, current: Int, favorites: Set<String>) {
        items = list
        currentIndex = current
        this.favorites = favorites
        notifyDataSetChanged()
    }

    class VH(v: View) : RecyclerView.ViewHolder(v) {
        val name: TextView = v.findViewById(R.id.item_name)
        val category: TextView = v.findViewById(R.id.item_category)
        val favorite: TextView = v.findViewById(R.id.item_favorite)
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): VH =
        VH(LayoutInflater.from(parent.context).inflate(R.layout.item_channel, parent, false))

    override fun onBindViewHolder(holder: VH, position: Int) {
        val ch = items[position]
        holder.name.text = "${position + 1}. ${ch.name}"
        holder.category.text = ch.category
        val selected = position == currentIndex
        holder.itemView.setBackgroundColor(
            if (selected) 0x553C8CFF.toInt() else Color.TRANSPARENT
        )
        holder.name.setTextColor(if (selected) 0xFF4D9FFF.toInt() else 0xFFEEEEEE.toInt())
        val fav = ch.name in favorites
        holder.favorite.text = if (fav) "★" else "☆"
        holder.itemView.setOnClickListener { onClick(ch, position) }
        holder.favorite.setOnClickListener { onFavorite(ch, position) }
    }

    override fun getItemCount() = items.size
}
