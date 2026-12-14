package com.wing.tv.data

/**
 * 内置直播频道 —— 央视频道 + 地方卫视。
 *
 * 2026-12-14 修正：上一版「有画面没声音」的真正原因不在解码器，而在容器类型判断。
 * 咪咕转发的源地址是 live.php?id=CCTV1，没有 .m3u8 后缀，播放器靠后缀猜类型，
 * 猜不到就按「普通文件」去解，直接抛 UnrecognizedInputFormatException，
 * 于是被当成线路故障，换到了后面那些 mp2 音轨的镜像线路——画面在、声音没有。
 * 现在在播放器里显式声明 HLS，并把这些 AAC 线路排在第一条。
 *
 * 仍然只有 mp2 音轨、暂时没有声音的频道：河南卫视、安徽卫视、山东卫视、
 * 深圳卫视、云南卫视、中央十六台（全网只找到 mp2/ac3 的源）。
 */
object CctvChannels {

    /** 内置频道（央视频道 + 地方卫视） */
    val CHANNELS: List<Channel> = listOf(
        Channel("中央一台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV1",
            "http://119.39.9.8:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0001_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央二台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV2",
            "http://119.39.9.8:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0002_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央三台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV3",
            "http://119.39.9.8:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0003_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央四台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV4",
            "http://119.39.9.8:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0004_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央五台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV5",
            "http://119.39.9.8:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0005_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央六台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV6",
            "http://113.90.154.189:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0006_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央七台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV7",
            "http://119.39.9.8:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0007_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央八台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV8",
            "http://119.39.9.8:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0008_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央九台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV9",
            "http://119.39.9.8:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0009_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV10",
            "http://119.39.9.8:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0010_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十一台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV11",
            "http://119.39.9.8:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0011_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十二台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV12",
            "http://113.90.154.189:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0012_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十三台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV13",
            "http://119.39.9.8:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0013_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十四台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV14",
            "http://119.39.9.8:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://124.90.45.52:9901/tsfile/live/0014_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十五台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV15",
            "http://119.39.9.8:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0015_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十六台", mutableListOf(
            "http://112.27.5.218:9901/tsfile/live/0016_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央十七台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV17",
            "http://113.90.154.189:9901/tsfile/live/0017_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "央视频道"),
        Channel("中央五+台", mutableListOf(
            "http://101.35.240.114:88/live.php?id=CCTV5p",
            "http://119.39.9.8:9901/tsfile/live/0141_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://118.193.115.2:9901/tsfile/live/0141_1.m3u8?key=txiptv&playlive=1&authid=0"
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
            "http://118.193.115.2:9901/tsfile/live/0122_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://119.39.9.8:9901/tsfile/live/0122_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://113.90.154.189:9901/tsfile/live/1065_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://120.237.39.10:9901/tsfile/live/1065_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("东方卫视", mutableListOf(
            "http://101.35.240.114:88/live.php?id=东方卫视",
            "http://bp-resource-dfl.bestv.cn/155/3/video.m3u8",
            "http://124.90.45.52:9901/tsfile/live/0107_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("广东卫视", mutableListOf(
            "http://101.35.240.114:88/live.php?id=广东卫视",
            "http://124.90.45.52:9901/tsfile/live/0125_1.m3u8?key=txiptv&playlive=1&authid=0",
            "http://112.27.5.218:9901/tsfile/live/0125_1.m3u8?key=txiptv&playlive=1&authid=0"
        ), "地方卫视"),
        Channel("江苏卫视", mutableListOf(
            "http://101.35.240.114:88/live.php?id=江苏卫视",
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
        ), "地方卫视")
    )

    /** 分类标签（与列表筛选一致） */
    const val CATEGORY_CCTV = "央视频道"
    const val CATEGORY_SATELLITE = "地方卫视"
}
