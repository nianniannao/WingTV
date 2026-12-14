package com.wing.tv.player.mp2;

import android.os.Handler;

import androidx.annotation.Nullable;
import androidx.media3.common.C;
import androidx.media3.common.Format;
import androidx.media3.common.MimeTypes;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.common.util.Util;
import androidx.media3.decoder.CryptoConfig;
import androidx.media3.decoder.DecoderException;
import androidx.media3.exoplayer.audio.AudioRendererEventListener;
import androidx.media3.exoplayer.audio.AudioSink;
import androidx.media3.exoplayer.audio.DecoderAudioRenderer;

/**
 * 专管 mp2 音轨的音频渲染器。
 *
 * 只认 audio/mpeg-L2：AAC 那些仍然交给系统的 MediaCodecAudioRenderer，
 * 这样已经正常的频道一点都不会被影响。
 */
@UnstableApi
public final class Mp2AudioRenderer extends DecoderAudioRenderer<Mp2Decoder> {

    public Mp2AudioRenderer(@Nullable Handler eventHandler,
                           @Nullable AudioRendererEventListener eventListener,
                           AudioSink audioSink) {
        super(eventHandler, eventListener, audioSink);
    }

    @Override
    public String getName() {
        return "WingMp2AudioRenderer";
    }

    @Override
    protected int supportsFormatInternal(Format format) {
        if (!MimeTypes.AUDIO_MPEG_L2.equals(format.sampleMimeType)) {
            return C.FORMAT_UNSUPPORTED_TYPE;
        }
        // 注意：AudioSink 只认 PCM，直接拿 mp2 的 Format 去问一定是「不支持」，
        // 必须先换算成 16bit PCM 再问（MediaCodecAudioRenderer 也是这么做的）。
        int channels = format.channelCount == Format.NO_VALUE ? 2 : format.channelCount;
        int rate = format.sampleRate == Format.NO_VALUE ? 48000 : format.sampleRate;
        Format pcm = Util.getPcmFormat(C.ENCODING_PCM_16BIT, channels, rate);
        boolean supported = sinkSupportsFormat(pcm);
        if (!supported) {
            android.util.Log.w("WingTV", "mp2 软解不可用：AudioSink 不支持 " + rate + "Hz " + channels + "ch PCM");
        }
        return supported ? C.FORMAT_HANDLED : C.FORMAT_UNSUPPORTED_SUBTYPE;
    }

    @Override
    protected Mp2Decoder createDecoder(Format format, @Nullable CryptoConfig cryptoConfig)
            throws DecoderException {
        android.util.Log.i("WingTV", "mp2 软解接管："
                + format.sampleRate + "Hz " + format.channelCount + "ch");
        return new Mp2Decoder(format.channelCount, format.sampleRate);
    }

    @Override
    protected Format getOutputFormat(Mp2Decoder decoder) {
        return new Format.Builder()
                .setSampleMimeType(MimeTypes.AUDIO_RAW)
                .setPcmEncoding(C.ENCODING_PCM_16BIT)
                .setChannelCount(decoder.getChannelCount())
                .setSampleRate(decoder.getSampleRate())
                .build();
    }
}
