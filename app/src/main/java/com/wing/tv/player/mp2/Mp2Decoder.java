package com.wing.tv.player.mp2;

import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.decoder.DecoderException;
import androidx.media3.decoder.DecoderInputBuffer;
import androidx.media3.decoder.SimpleDecoder;
import androidx.media3.decoder.SimpleDecoderOutputBuffer;

import java.nio.ByteBuffer;

/**
 * 把 Mp2StreamDecoder 接进 media3：输入是 TS/HLS 解出来的 mp2 原始帧，输出是 16bit 交错 PCM。
 */
@UnstableApi
public final class Mp2Decoder
        extends SimpleDecoder<DecoderInputBuffer, SimpleDecoderOutputBuffer, DecoderException> {

    private final Mp2StreamDecoder core = new Mp2StreamDecoder();
    private final short[] pcm = new short[Mp2StreamDecoder.SAMPLES_PER_FRAME * 2];

    private int channelCount;
    private int sampleRate;
    private long baseTimeUs = C.TIME_UNSET;
    private long samplesOut;

    public Mp2Decoder(int channelCount, int sampleRate) {
        super(new DecoderInputBuffer[1], new SimpleDecoderOutputBuffer[1]);
        this.channelCount = channelCount > 0 ? channelCount : 0;
        this.sampleRate = sampleRate > 0 ? sampleRate : 0;
        setInitialInputBufferSize(16 * 1024);
    }

    public int getChannelCount() {
        return channelCount > 0 ? channelCount : 2;
    }

    public int getSampleRate() {
        return sampleRate > 0 ? sampleRate : 48000;
    }

    @Override
    public String getName() {
        return "WingMp2Decoder";
    }

    @Override
    protected DecoderInputBuffer createInputBuffer() {
        return new DecoderInputBuffer(DecoderInputBuffer.BUFFER_REPLACEMENT_MODE_NORMAL);
    }

    @Override
    protected SimpleDecoderOutputBuffer createOutputBuffer() {
        return new SimpleDecoderOutputBuffer(this::releaseOutputBuffer);
    }

    @Override
    protected DecoderException createUnexpectedDecodeException(Throwable error) {
        return new DecoderException("mp2 软解出现意外异常", error);
    }

    @Nullable
    @Override
    protected DecoderException decode(DecoderInputBuffer inputBuffer,
                                      SimpleDecoderOutputBuffer outputBuffer,
                                      boolean reset) {
        if (reset) {
            core.reset();
            baseTimeUs = C.TIME_UNSET;
            samplesOut = 0;
            return null;
        }
        if (inputBuffer.isEndOfStream()) {
            return null;
        }

        ByteBuffer input = inputBuffer.data;
        if (input != null && input.remaining() > 0) {
            byte[] bytes = new byte[input.remaining()];
            input.get(bytes);
            core.feed(bytes, 0, bytes.length);
        }

        int frames = core.decodeNext(pcm);
        if (frames <= 0) {
            return null;
        }
        if (core.channelCount() > 0) {
            channelCount = core.channelCount();
        }
        if (core.sampleRate() > 0) {
            sampleRate = core.sampleRate();
        }
        if (baseTimeUs == C.TIME_UNSET) {
            baseTimeUs = inputBuffer.timeUs == C.TIME_UNSET ? 0 : inputBuffer.timeUs;
        }

        if (samplesOut == 0) {
            android.util.Log.i("WingTV", "mp2 首帧解码成功：" + sampleRate + "Hz " + channelCount + "ch "
                    + frames + " 采样/帧");
        }
        long timeUs = baseTimeUs + (sampleRate > 0 ? samplesOut * 1_000_000L / sampleRate : 0);
        int byteCount = frames * channelCount * 2;
        ByteBuffer out = outputBuffer.init(timeUs, byteCount);
        out.asShortBuffer().put(pcm, 0, frames * channelCount);
        samplesOut += frames;
        return null;
    }
}
