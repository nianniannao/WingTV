package com.wing.tv.player.mp2;

/**
 * MPEG-1/2/2.5 Audio Layer II 帧头解析（只认 Layer II）。
 */
final class Mp2Header {

    static final int MPEG25 = 0;
    static final int MPEG2 = 2;
    static final int MPEG1 = 3;

    static final int STEREO = 0;
    static final int JOINT_STEREO = 1;
    static final int DUAL_CHANNEL = 2;
    static final int SINGLE_CHANNEL = 3;

    private static final int[] BITRATE_MPEG1 = {
            0, 32, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320, 384, 0
    };
    private static final int[] BITRATE_LSF = {
            0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160, 0
    };
    private static final int[] SAMPLE_RATE_BASE = {44100, 48000, 32000};

    private int version;
    private int bitrateIndex;
    private int sampleRateIndex;
    private int padding;
    private int mode;
    private int modeExtension;
    private int protectionBit;

    int bitrateKbps;
    int sampleRate;
    int frameSize;
    private int numberOfSubbands = 32;

    boolean parse(byte[] b, int off) {
        if (off + 4 > b.length) {
            return false;
        }
        int h = ((b[off] & 0xFF) << 24) | ((b[off + 1] & 0xFF) << 16)
                | ((b[off + 2] & 0xFF) << 8) | (b[off + 3] & 0xFF);
        if ((h & 0xFFE00000) != 0xFFE00000) {
            return false;
        }
        version = (h >>> 19) & 0x3;
        int layer = (h >>> 17) & 0x3;
        protectionBit = (h >>> 16) & 0x1;
        bitrateIndex = (h >>> 12) & 0xF;
        sampleRateIndex = (h >>> 10) & 0x3;
        padding = (h >>> 9) & 0x1;
        mode = (h >>> 6) & 0x3;
        modeExtension = (h >>> 4) & 0x3;

        if (layer != 2 || version == 1 || bitrateIndex == 0 || bitrateIndex == 15 || sampleRateIndex == 3) {
            return false;
        }
        bitrateKbps = (version == MPEG1 ? BITRATE_MPEG1 : BITRATE_LSF)[bitrateIndex];
        int sr = SAMPLE_RATE_BASE[sampleRateIndex];
        sampleRate = version == MPEG1 ? sr : (version == MPEG2 ? sr / 2 : sr / 4);
        numberOfSubbands = computeNumberOfSubbands();
        int coefficient = version == MPEG1 ? 144 : 72;
        frameSize = coefficient * bitrateKbps * 1000 / sampleRate + padding;
        if (frameSize < 24) {
            return false;
        }
        return true;
    }

    int version() {
        return version;
    }

    int bitrateIndex() {
        return bitrateIndex;
    }

    int mode() {
        return mode;
    }

    int modeExtension() {
        return modeExtension;
    }

    int protectionBit() {
        return protectionBit;
    }

    int channelCount() {
        return mode == SINGLE_CHANNEL ? 1 : 2;
    }

    int numberOfSubbands() {
        return numberOfSubbands;
    }

    int intensityStereoBound() {
        int bound = (modeExtension + 1) * 4;
        return Math.min(bound, numberOfSubbands);
    }

    /**
     * 编码子带数（ISO 11172-3 Table 3-B.2 的 sblimit）。这一条特别容易被漏掉：
     * 低码率下码流里只有前 8/12 个子带，28 个以上是不存在的，按 32 个去读就会全部错位。
     */
    private int computeNumberOfSubbands() {
        int channelBitrate = bitrateIndex;
        if (mode != SINGLE_CHANNEL) {
            if (channelBitrate == 4) {
                channelBitrate = 1;
            } else {
                channelBitrate -= 4;
            }
        }
        if (channelBitrate == 1 || channelBitrate == 2) {
            return sampleRateIndex == 2 ? 12 : 8;
        }
        if (sampleRateIndex == 1 || (channelBitrate >= 3 && channelBitrate <= 5)) {
            return 27;
        }
        return 30;
    }
}
