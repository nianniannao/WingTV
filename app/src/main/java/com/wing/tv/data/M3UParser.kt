package com.wing.tv.data

/**
 * M3U / M3U8 直播源解析器
 * 同时兼容两种常见格式：
 * 1. 标准 M3U：#EXTINF:-1 tvg-id="cctv1" tvg-name="CCTV-1" group-title="央视",CCTV-1 综合\nhttp://...
 * 2. 纯文本：频道名,http://... （或 频道名#http://...）
 */
object M3UParser {

    /**
     * 频道名清洗：去掉「720p/AAC」「1080p/MP2」这类清晰度、编码后缀。
     * 很多源把同一个频道按清晰度拆成好几行，名字不同会被当成好几个频道，
     * 结果每个频道只剩一条线路，断了就没得换。清洗后它们合并成「一个频道 + 多条线路」。
     */
    private val qualitySuffix = Regex("""\s+\d{3,4}[pPiIkK]\s*/\s*\S+$""")
    private val qualityOnly = Regex("""\s+\d{3,4}[pPiIkK]$""")
    private val bracketNoise = Regex("""\s*[（(]\s*\d{3,4}[pPiIkK]\s*[)）]\s*$""")

    fun cleanName(raw: String): String {
        var n = raw.trim()
        n = qualitySuffix.replace(n, "")
        n = bracketNoise.replace(n, "")
        n = qualityOnly.replace(n, "")
        return n.trim()
    }

    fun parse(text: String): List<Channel> {
        val map = LinkedHashMap<String, Channel>()
        var pendingName: String? = null
        var pendingGroup = ""

        text.lineSequence().forEach { rawLine ->
            val line = rawLine.trim()
            when {
                line.startsWith("#EXTINF") -> {
                    val name = line.substringAfterLast(',', "").trim()
                        .ifEmpty { parseAttr(line, "tvg-name").ifEmpty { "未知频道" } }
                    pendingGroup = parseAttr(line, "group-title")
                    pendingName = cleanName(name)
                }
                line.isEmpty() || line.startsWith("#") -> Unit
                else -> {
                    // URL 行
                    if (line.contains(',') && !line.startsWith("http") && line.contains("http")) {
                        // 纯文本格式: 频道名,url
                        val idx = line.indexOfFirst { it == ',' || it == '#' }
                        if (idx > 0) {
                            addChannel(map, line.substring(0, idx).trim(), line.substring(idx + 1).trim(), "")
                            return@forEach
                        }
                    }
                    val name = pendingName ?: "未知频道"
                    addChannel(map, name, line, pendingGroup)
                    pendingName = null
                    pendingGroup = ""
                }
            }
        }
        return map.values.toList()
    }

    private fun addChannel(map: LinkedHashMap<String, Channel>, rawName: String, url: String, group: String) {
        val name = cleanName(rawName)
        if (name.isEmpty() || !url.startsWith("http")) return
        val existing = map[name]
        if (existing != null) {
            if (url !in existing.urls) existing.urls.add(url)
            if (existing.category.isEmpty() && group.isNotEmpty()) existing.category = group
        } else {
            map[name] = Channel(name, mutableListOf(url), group)
        }
    }

    private fun parseAttr(line: String, attr: String): String {
        val re = Regex("""$attr="([^"]*)"""")
        return re.find(line)?.groupValues?.get(1)?.trim().orEmpty()
    }
}
