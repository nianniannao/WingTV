package com.wing.tv.player.mp2;

import android.content.Context;
import android.os.Handler;

import androidx.annotation.Nullable;
import androidx.media3.common.util.UnstableApi;
import androidx.media3.exoplayer.DefaultRenderersFactory;
import androidx.media3.exoplayer.Renderer;
import androidx.media3.exoplayer.audio.AudioCapabilities;
import androidx.media3.exoplayer.audio.AudioRendererEventListener;
import androidx.media3.exoplayer.audio.DefaultAudioSink;
import androidx.media3.exoplayer.audio.MediaCodecAudioRenderer;
import androidx.media3.exoplayer.metadata.MetadataOutput;
import androidx.media3.exoplayer.text.TextOutput;
import androidx.media3.exoplayer.video.VideoRendererEventListener;

import java.util.ArrayList;
import java.util.List;

/**
 * 在 ExoPlayer 的默认渲染器列表里，把 mp2 软解插到系统音频解码器前面。
 *
 * 顺序很关键：ExoPlayer 会挑第一个 supportsFormat 非 unsupported 的渲染器，
 * 所以 mp2 软解必须排在 MediaCodecAudioRenderer 之前；而它只认 mp2，
 * 其余格式自动落回系统解码器，行为和原来完全一样。
 */
@UnstableApi
public final class WingRenderersFactory extends DefaultRenderersFactory {

    private final Context context;

    public WingRenderersFactory(Context context) {
        super(context);
        this.context = context.getApplicationContext();
    }

    @Override
    public Renderer[] createRenderers(Handler eventHandler,
                                      VideoRendererEventListener videoRendererEventListener,
                                      AudioRendererEventListener audioRendererEventListener,
                                      TextOutput textRendererOutput,
                                      MetadataOutput metadataRendererOutput) {
        Renderer[] defaults = super.createRenderers(eventHandler, videoRendererEventListener,
                audioRendererEventListener, textRendererOutput, metadataRendererOutput);
        List<Renderer> list = new ArrayList<>(defaults.length + 1);
        boolean inserted = false;
        for (Renderer renderer : defaults) {
            if (!inserted && renderer instanceof MediaCodecAudioRenderer) {
                list.add(createMp2Renderer(eventHandler, audioRendererEventListener));
                inserted = true;
            }
            list.add(renderer);
        }
        if (!inserted) {
            list.add(createMp2Renderer(eventHandler, audioRendererEventListener));
        }
        return list.toArray(new Renderer[0]);
    }

    private Renderer createMp2Renderer(Handler eventHandler,
                                       @Nullable AudioRendererEventListener listener) {
        DefaultAudioSink sink = new DefaultAudioSink.Builder()
                .setAudioCapabilities(AudioCapabilities.getCapabilities(context))
                .build();
        return new Mp2AudioRenderer(eventHandler, listener, sink);
    }
}
