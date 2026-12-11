package com.wing.tv.data

/**
 * 内置直播频道 —— 频道阵容取自 tv.apk（央视频道 + 地方卫视），
 * 央视 / 卫视线路接入 IPTV 河南移动（txiptv）稳定源，河南卫视优先使用河南移动线路。
 *
 * 说明：
 * - 河南移动 IPTV 源（key=txiptv&playlive=1&authid=0）在河南移动宽带 / 移动流量下最稳定；
 *   非移动网络下自动回落到备用线路。
 * - 每个频道含多条线路，播放失败自动切换下一条。
 * - 频道与源可在 App 设置中增删、本地导入、订阅更新。
 */
object CctvChannels {

    /** 内置频道（央视频道 + 地方卫视） */
    val CHANNELS: List<Channel> = listOf(
        // ================= 央视频道 ================
        Channel("中央一台", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://120.237.39.10:9901/tsfile/live/1015_1.m3u8?key=txiptv&playlive=1&down=1",
            "https://ldncctvwbndtxy.liveplay.myqcloud.com/ldncctvwbnd/ldcctv1_2/index.m3u8"
        ), "央视频道"),
        Channel("中央二台", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0002_1.m3u8?key=txiptv"
        ), "央视频道"),
        Channel("中央三台", mutableListOf(
            "http://112.27.5.218:9901/tsfile/live/faacts/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://120.237.39.10:9901/tsfile/live/1017_1.m3u8?key=txiptv&playlive=1&down=1"
        ), "央视频道"),
        Channel("中央四台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://153.0.171.163:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://119.39.9.8:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=0&authid=0"
        ), "央视频道"),
        Channel("中央五台", mutableListOf(
            "http://183.223.157.33:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/1016_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央五+台", mutableListOf(
            "http://118.193.115.2:9901/tsfile/live/0141_1.m3u8?key=txiptv",
            "http://223.78.65.165:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/cctv5p.m3u8"
        ), "央视频道"),
        Channel("中央六台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/1017_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/cctv6hd.m3u8"
        ), "央视频道"),
        Channel("中央七台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/cctv7hd.m3u8"
        ), "央视频道"),
        Channel("中央八台", mutableListOf(
            "http://113.90.154.189:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/1018_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央九台", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/1008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "https://xykt-fix.github.io/Y77.m3u8"
        ), "央视频道"),
        Channel("中央十台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/cctv10hd.m3u8"
        ), "央视频道"),
        Channel("中央十一台", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqbv/cctv11hd.m3u8?auth=test20251009",
            "http://74.91.26.218:82/live/cctv11hd.m3u8"
        ), "央视频道"),
        Channel("中央十二台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://183.223.157.33:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十三台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://153.0.171.163:9901/tsfile/live/1012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "https://event.pull.hebtv.com/jishi/cp1.m3u8"
        ), "央视频道"),
        Channel("中央十四台", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "https://event.pull.hebtv.com/jishi/cp2.m3u8"
        ), "央视频道"),
        Channel("中央十五台", mutableListOf(
            "http://113.90.154.189:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/1014_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十六台", mutableListOf(
            "http://112.27.5.218:9901/tsfile/live/faacts/1001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/cctv16hd.m3u8"
        ), "央视频道"),
        Channel("中央十七台", mutableListOf(
            "http://113.90.154.189:9901/tsfile/live/0017_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央4K高清台", mutableListOf(
            "http://198.204.240.250:82/live/cctv4k.m3u8",
            "http://192.151.150.154/live/cctv4k.m3u8"
        ), "央视频道"),
        Channel("中央8K超清台", mutableListOf(
            "http://192.151.150.154/live/cctv8k.m3u8"
        ), "央视频道"),
        Channel("CCTV+ 1 (CGTN英文)", mutableListOf(
            "https://cd-live-stream.news.cctvplus.com/live/smil:CHANNEL1.smil/playlist.m3u8"
        ), "央视频道"),
        Channel("CCTV+ 2 (CGTN纪录)", mutableListOf(
            "https://cd-live-stream.news.cctvplus.com/live/smil:CHANNEL2.smil/playlist.m3u8"
        ), "央视频道"),
        Channel("怀旧剧场", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/hjjc.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("第一剧场", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/dyjc.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("风云剧场", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/fyjc.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("风云足球", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/fyzq.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("风云音乐", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/fyyy.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("女性时尚", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/nxss.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("高尔夫网球", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/gefwq.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("央视文化精品", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/ysjp.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("世界地理", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/sjdl.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("央视台球", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/ystq.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("卫生健康", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/wsjk.m3u8?auth=testpub"
        ), "央视频道"),
        Channel("兵器科技", mutableListOf(
            "http://38.75.136.137:98/gslb/dsdqpub/gfjs.m3u8?auth=testpub"
        ), "央视频道"),
        // ================= 地方卫视 ================
        Channel("河南卫视", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0113_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://119.39.9.8:9901/tsfile/live/0139_1.m3u8?key=txiptv&playlive=0&authid=0",
            "http://tvcdn.stream3.hndt.com/tv/65c4a6d5017e1000b2b6ea2500000000_transios/playlist.m3u8?wsSecret=5cfdda6543f8c3da299448c1465ce512&wsTime=1794053078"
        ), "地方卫视"),
        Channel("安徽卫视", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0130_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://123.138.216.44:9901/tsfile/live/0130_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("北京卫视", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0122_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0122_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://120.237.39.10:9901/tsfile/live/1065_1.m3u8?key=txiptv&playlive=1&down=1"
        ), "地方卫视"),
        Channel("东方卫视", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0107_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://153.0.171.163:9901/tsfile/live/0107_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("广东卫视", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0125_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://153.0.171.163:9901/tsfile/live/0125_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("江苏卫视", mutableListOf(
            "http://124.90.45.52:9901/tsfile/live/0127_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/jshd.m3u8"
        ), "地方卫视"),
        Channel("山东卫视", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0131_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/sdhd.m3u8"
        ), "地方卫视"),
        Channel("深圳卫视", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0126_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://119.39.9.8:9901/tsfile/live/0126_1.m3u8?key=txiptv&playlive=0&authid=0"
        ), "地方卫视"),
        Channel("四川卫视", mutableListOf(
            "http://120.237.39.10:9901/tsfile/live/1060_1.m3u8?key=txiptv&playlive=1&down=1"
        ), "地方卫视"),
        Channel("云南卫视", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0119_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("浙江卫视", mutableListOf(
            "http://153.0.171.163:9901/tsfile/live/0124_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://74.91.26.218:82/live/zjhd.m3u8"
        ), "地方卫视")
    )

    /** 分类标签（与列表筛选一致） */
    const val CATEGORY_CCTV = "央视频道"
    const val CATEGORY_SATELLITE = "地方卫视"
}
