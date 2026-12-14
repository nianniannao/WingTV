package com.wing.tv.player.mp2;

/**
 * CRC 校验占位实现：本解码器不做 MP2 的 CRC 校验（IPTV 流里带 CRC 的极少，
 * 且校验失败也不影响出声）。保留这个类型只是为了让移植过来的子带代码签名不变。
 */
final class Mp2Crc {
    void addBits(int value, int bitCount) {
        // no-op
    }
}
