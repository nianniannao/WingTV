package com.wing.tv.player.mp2;

/** 与 MP2 子带 put_next_sample 约定一致：1=左, 2=右, 3=双声道。 */
final class Mp2OutputChannels {
    static final int LEFT_CHANNEL = 1;
    static final int RIGHT_CHANNEL = 2;
    static final int BOTH_CHANNELS = 3;

    private Mp2OutputChannels() {
    }
}
