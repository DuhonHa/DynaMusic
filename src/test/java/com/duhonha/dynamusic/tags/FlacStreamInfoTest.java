package com.duhonha.dynamusic.tags;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FlacStreamInfoTest {

    private static byte[] flac(long rate, long samples) {
        byte[] bytes = new byte[42];
        bytes[0] = 0x66;
        bytes[1] = 0x4C;
        bytes[2] = 0x61;
        bytes[3] = 0x43;
        bytes[7] = 34;
        bytes[18] = (byte) (rate >> 12);
        bytes[19] = (byte) (rate >> 4);
        bytes[20] = (byte) ((rate & 0xF) << 4 | 0x02);
        bytes[21] = (byte) ((samples >> 32) & 0x0F);
        bytes[22] = (byte) (samples >> 24);
        bytes[23] = (byte) (samples >> 16);
        bytes[24] = (byte) (samples >> 8);
        bytes[25] = (byte) samples;
        return bytes;
    }

    @Test
    void readsLengthFromStreamInfo() throws IOException {
        assertEquals(180_000, FlacStreamInfo.millis(ByteSource.ofBytes(flac(44_100, 44_100L * 180))));
    }

    @Test
    void readsHighResolutionAndLongTracks() throws IOException {
        assertEquals(4_000_000, FlacStreamInfo.millis(ByteSource.ofBytes(flac(192_000, 192_000L * 4_000))));
    }

    @Test
    void unknownWhenNotFlac() throws IOException {
        assertEquals(FlacStreamInfo.UNKNOWN, FlacStreamInfo.millis(ByteSource.ofBytes(new byte[42])));
    }

    @Test
    void unknownWhenTooShort() throws IOException {
        assertEquals(FlacStreamInfo.UNKNOWN, FlacStreamInfo.millis(ByteSource.ofBytes(new byte[10])));
    }

    @Test
    void unknownWhenTotalSamplesUnset() throws IOException {
        assertEquals(FlacStreamInfo.UNKNOWN, FlacStreamInfo.millis(ByteSource.ofBytes(flac(44_100, 0))));
    }
}
