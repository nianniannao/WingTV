package com.wing.tv.player.mp2;

/**
 * 极简 MSB-first 位读取器，只服务于 MP2 帧内的定长字段读取。
 */
final class Mp2Bitstream {

    private byte[] buf;
    private int pos;
    private int limit;
    private long acc;
    private int accBits;

    void setBuffer(byte[] b, int offset, int length) {
        buf = b;
        pos = offset;
        limit = offset + length;
        acc = 0L;
        accBits = 0;
    }

    int getBits(int n) {
        while (accBits < n) {
            if (pos >= limit) {
                throw new IllegalStateException("mp2 bitstream overrun");
            }
            acc = (acc << 8) | (buf[pos++] & 0xFF);
            accBits += 8;
        }
        accBits -= n;
        return (int) ((acc >>> accBits) & ((1L << n) - 1));
    }

    /** 当前读取位置（相对 buffer 起点的字节数），仅调试用。 */
    int bytesConsumed(int baseOffset) {
        return pos - baseOffset;
    }
}
