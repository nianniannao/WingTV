package com.wing.tv.data

/**
 * 内置直播频道 —— 央视频道 + 地方卫视。
 *
 * 2026-12-11 二次实测重建：每条线路连续拉 5 个分片测速，按「零丢片、单分片耗时最短」
 * 排序，并尽量把同一频道的线路分散在不同节点上。播放顺序就是这张表的顺序：
 * 头一条是实测最快的那条，后面几条是同台备用。
 *
 * - 线路为河南移动 IPTV（key=txiptv）镜像节点，河南移动宽带 / 移动流量下最快；
 * - 已剔除全网失效的频道（4K/8K 与 12 个付费剧场台）；
 * - 频道与源仍可在 App 设置中增删、本地导入、订阅更新。
 */
object CctvChannels {

    /** 内置频道（央视频道 + 地方卫视） */
    val CHANNELS: List<Channel> = listOf(
        Channel("中央一台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央二台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央三台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央四台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央五台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央六台", mutableListOf(
            "http://113.90.154.189:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央七台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央八台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央九台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十一台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十二台", mutableListOf(
            "http://113.90.154.189:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十三台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十四台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十五台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十六台", mutableListOf(
            "http://112.27.5.218:9901/tsfile/live/0016_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十七台", mutableListOf(
            "http://113.90.154.189:9901/tsfile/live/0017_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央五+台", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0141_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0141_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央4K高清台", mutableListOf(

        ), "央视频道"),
        Channel("中央8K超清台", mutableListOf(

        ), "央视频道"),
        Channel("CCTV+ 1 (CGTN英文)", mutableListOf(
            "https://english-livebkali.cgtn.com/live/encgtn_0.m3u8",
            "http://english-livetx.cgtn.com/hls/yypdyyctzb_hd.m3u8"
        ), "央视频道"),
        Channel("CCTV+ 2 (CGTN纪录)", mutableListOf(
            "https://english-livebkali.cgtn.com/live/doccgtn_0.m3u8"
        ), "央视频道"),

        // ================= 地方卫视 ================
        Channel("河南卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0113_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0113_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0113_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0113_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("安徽卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0130_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://123.138.216.44:9901/tsfile/live/0130_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0130_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0130_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("北京卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0122_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/1065_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://120.237.39.10:9901/tsfile/live/1065_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0122_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("东方卫视", mutableListOf(
            "http://bp-resource-dfl.bestv.cn/155/3/video.m3u8",
            "http://124.90.45.52:9901/tsfile/live/0107_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("广东卫视", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0125_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0125_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("江苏卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0127_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0127_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0127_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("山东卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0131_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0131_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0131_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("深圳卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0126_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0126_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0126_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0126_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("四川卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0128_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0128_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/1060_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://120.237.39.10:9901/tsfile/live/1060_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("云南卫视", mutableListOf(
            "http://119.39.9.8:9901/tsfile/live/0119_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0119_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0119_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("浙江卫视", mutableListOf(
            "http://ali-xwl.cztv.com/live/channel011080Plxw.m3u8",
            "http://119.39.9.8:9901/tsfile/live/0124_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0124_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0124_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("怀旧剧场", mutableListOf(

        ), "央视频道"),
        Channel("第一剧场", mutableListOf(

        ), "央视频道"),
        Channel("风云剧场", mutableListOf(

        ), "央视频道"),
        Channel("风云足球", mutableListOf(

        ), "央视频道"),
        Channel("风云音乐", mutableListOf(

        ), "央视频道"),
        Channel("女性时尚", mutableListOf(

        ), "央视频道"),
        Channel("高尔夫网球", mutableListOf(

        ), "央视频道"),
        Channel("央视文化精品", mutableListOf(

        ), "央视频道"),
        Channel("世界地理", mutableListOf(

        ), "央视频道"),
        Channel("央视台球", mutableListOf(

        ), "央视频道"),
        Channel("卫生健康", mutableListOf(

        ), "央视频道"),
        Channel("兵器科技", mutableListOf(

        ), "央视频道")
    )

    /** 分类标签（与列表筛选一致） */
    const val CATEGORY_CCTV = "央视频道"
    const val CATEGORY_SATELLITE = "地方卫视"
}
