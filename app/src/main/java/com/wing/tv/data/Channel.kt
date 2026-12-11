package com.wing.tv.data

/**
 * 频道数据模型
 * @param name   频道名，如 CCTV-1
 * @param urls   该频道的所有可用直播线路（同一频道可能有多条线路，用于容错切换）
 * @param category 频道分类（来自 m3u 的 group-title），如 央视 / 卫视
 * @param currentUrlIndex 当前使用的线路下标
 */
data class Channel(
    var name: String,
    val urls: MutableList<String> = mutableListOf(),
    var category: String = "",
    var currentUrlIndex: Int = 0
) {
    val currentUrl: String get() = urls.getOrNull(currentUrlIndex) ?: urls.firstOrNull().orEmpty()

    /** 播放出错时切换到下一条线路，返回是否还有线路可切 */
    fun switchToNextUrl(): Boolean {
        if (urls.size <= 1) return false
        currentUrlIndex = (currentUrlIndex + 1) % urls.size
        return true
    }
}
