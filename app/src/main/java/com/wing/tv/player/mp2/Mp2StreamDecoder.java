package com.wing.tv.player.mp2;

/**
 * MP2 码流解码器：负责从字节流里找同步、切帧、把一帧解成 PCM。
 *
 * 这个类刻意不依赖 Android / media3，方便在 PC 上用 javac 直接跑，和 ffmpeg 的输出做比对。
 * 只处理 Layer II（直播源里 99% 的 mp2 都是 MPEG-1 Layer II 48kHz 双声道）。
 */
public final class Mp2StreamDecoder {

    public static final int SAMPLES_PER_FRAME = 1152;

    private static final int MAX_BUFFER = 256 * 1024;

    private byte[] buf = new byte[16 * 1024];
    private int len;

    private final Mp2Header header = new Mp2Header();
    private final Mp2Bitstream bitstream = new Mp2Bitstream();
    private final Mp2SynthesisFilter filter1 = new Mp2SynthesisFilter(32700.0f);
    private final Mp2SynthesisFilter filter2 = new Mp2SynthesisFilter(32700.0f);

    private int channelCount;
    private int sampleRate;
    private int consecutiveErrors;

    /** 调试开关：打开后解码失败会打印异常栈，只在排查问题时用。 */
    public static volatile boolean debug;

    /** 解出来的总采样帧数（每声道），用于上层算时间戳。 */
    private long decodedSamples;

    public void reset() {
        len = 0;
        channelCount = 0;
        sampleRate = 0;
        consecutiveErrors = 0;
        decodedSamples = 0;
        filter1.reset();
        filter2.reset();
    }

    public int channelCount() {
        return channelCount;
    }

    public int sampleRate() {
        return sampleRate;
    }

    public long decodedSamples() {
        return decodedSamples;
    }

    public void feed(byte[] data, int offset, int length) {
        if (length <= 0) {
            return;
        }
        ensureCapacity(len + length);
        System.arraycopy(data, offset, buf, len, length);
        len += length;
        if (len > MAX_BUFFER) {
            // 出问题时不要无限吃内存：只留最后一帧可能要用的尾巴
            int keep = Math.min(len, 8 * 1024);
            System.arraycopy(buf, len - keep, buf, 0, keep);
            len = keep;
        }
    }

    /**
     * 从内部缓冲里解出一帧。
     *
     * @param out 输出 PCM（交织），容量至少 SAMPLES_PER_FRAME * 2
     * @return 解出的每声道采样帧数（固定 1152）；0 表示数据不够，等下一批；-1 表示这一轮只丢掉了垃圾数据
     */
    public int decodeNext(short[] out) {
        int pos = 0;
        while (true) {
            if (len - pos < 4) {
                shift(pos);
                return 0;
            }
            if (!header.parse(buf, pos)) {
                pos++;
                continue;
            }
            int frameSize = header.frameSize;
            if (frameSize <= 0 || len - pos < frameSize) {
                // 帧还没收全
                shift(pos);
                return consecutiveErrors > 32 ? -2 : 0;
            }
            int samples = decodeFrame(pos, frameSize, out);
            if (samples > 0) {
                shift(pos + frameSize);
                consecutiveErrors = 0;
                decodedSamples += samples;
                return samples;
            }
            // 帧头看着像但解不动，往后挪一个字节重新找
            pos++;
            consecutiveErrors++;
            if (consecutiveErrors > 64) {
                shift(pos);
                consecutiveErrors = 0;
                return -2;
            }
        }
    }

    private int decodeFrame(int frameOffset, int frameSize, short[] out) {
        int protection = header.protectionBit();
        int bodyOffset = frameOffset + 4 + (protection == 0 ? 2 : 0);
        int bodyLength = frameOffset + frameSize - bodyOffset;
        if (bodyLength <= 0) {
            return -1;
        }

        int mode = header.mode();
        int channels = (mode == Mp2Header.SINGLE_CHANNEL) ? 1 : 2;
        int subbands = header.numberOfSubbands();

        int prevChannelCount = channelCount;
        channelCount = channels;
        sampleRate = header.sampleRate;
        if (prevChannelCount != 0 && prevChannelCount != channels) {
            filter1.reset();
            filter2.reset();
        }

        if (!readFrameBody(bodyOffset, bodyLength, mode, channels, subbands, out)) {
            return -1;
        }
        return SAMPLES_PER_FRAME;
    }

    private boolean readFrameBody(int bodyOffset, int bodyLength, int mode, int channels,
                                  int subbandCount, short[] out) {
        bitstream.setBuffer(buf, bodyOffset, bodyLength);

        Mp2Subband[] table = new Mp2Subband[subbandCount];
        try {
            if (mode == Mp2Header.SINGLE_CHANNEL) {
                for (int i = 0; i < subbandCount; i++) {
                    table[i] = new SubbandLayer2(i);
                }
            } else if (mode == Mp2Header.JOINT_STEREO) {
                int bound = header.intensityStereoBound();
                if (bound > subbandCount) {
                    bound = subbandCount;
                }
                int i = 0;
                for (; i < bound; i++) {
                    table[i] = new SubbandLayer2Stereo(i);
                }
                for (; i < subbandCount; i++) {
                    table[i] = new SubbandLayer2IntensityStereo(i);
                }
            } else {
                for (int i = 0; i < subbandCount; i++) {
                    table[i] = new SubbandLayer2Stereo(i);
                }
            }

            for (int i = 0; i < subbandCount; i++) {
                table[i].readAllocation(bitstream, header, null);
            }
            for (int i = 0; i < subbandCount; i++) {
                ((SubbandLayer2) table[i]).readScaleFactorSelection(bitstream, null);
            }
            for (int i = 0; i < subbandCount; i++) {
                table[i].readScaleFactor(bitstream, header);
            }

            int whichChannels = channels == 1
                    ? Mp2OutputChannels.LEFT_CHANNEL
                    : Mp2OutputChannels.BOTH_CHANNELS;
            Mp2SynthesisFilter right = channels == 2 ? filter2 : null;

            int writePos = 0;
            boolean readReady;
            boolean writeReady;
            do {
                readReady = false;
                for (int i = 0; i < subbandCount; i++) {
                    readReady = table[i].readSampleData(bitstream);
                }
                do {
                    writeReady = false;
                    for (int i = 0; i < subbandCount; i++) {
                        writeReady = table[i].put_next_sample(whichChannels, filter1, right);
                    }
                    filter1.calculatePcmSamples(out, writePos, channels);
                    if (channels == 2) {
                        filter2.calculatePcmSamples(out, writePos + 1, channels);
                    }
                    writePos += 32 * channels;
                } while (!writeReady);
            } while (!readReady);
        } catch (RuntimeException e) {
            // 帧数据坏了（截断、位流越界）：丢弃这一帧，不要影响后续
            if (debug) {
                e.printStackTrace();
            }
            return false;
        }
        return true;
    }

    private void shift(int consumed) {
        if (consumed <= 0) {
            return;
        }
        if (consumed >= len) {
            len = 0;
            return;
        }
        System.arraycopy(buf, consumed, buf, 0, len - consumed);
        len -= consumed;
    }

    private void ensureCapacity(int needed) {
        if (needed <= buf.length) {
            return;
        }
        int size = buf.length;
        while (size < needed) {
            size <<= 1;
        }
        byte[] nb = new byte[size];
        System.arraycopy(buf, 0, nb, 0, len);
        buf = nb;
    }
}
