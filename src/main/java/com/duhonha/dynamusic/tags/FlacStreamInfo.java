package com.duhonha.dynamusic.tags;

import java.io.IOException;
import java.util.Arrays;

final class FlacStreamInfo {

    static final long UNKNOWN = -1;

    private static final byte[] STREAM_MARKER = {0x66, 0x4C, 0x61, 0x43};
    private static final int STREAMINFO_TYPE = 0;
    private static final int BLOCK_TYPE_MASK = 0x7F;
    private static final int RATE_OFFSET = 18;
    private static final int HEADER_BYTES = 26;
    private static final long MILLIS_PER_SECOND = 1000;

    private FlacStreamInfo() {
    }

    static long millis(ByteSource source) throws IOException {
        long start = Id3Prefix.size(source);
        if (source.length() - start < HEADER_BYTES) return UNKNOWN;
        byte[] head = new byte[HEADER_BYTES];
        source.readAt(start, head, HEADER_BYTES);
        if (!Arrays.equals(Arrays.copyOf(head, STREAM_MARKER.length), STREAM_MARKER)) return UNKNOWN;
        if ((head[4] & BLOCK_TYPE_MASK) != STREAMINFO_TYPE) return UNKNOWN;
        long rate = ((head[RATE_OFFSET] & 0xFFL) << 12) | ((head[RATE_OFFSET + 1] & 0xFFL) << 4)
                | ((head[RATE_OFFSET + 2] & 0xF0L) >> 4);
        long samples = ((head[RATE_OFFSET + 3] & 0x0FL) << 32) | ((head[RATE_OFFSET + 4] & 0xFFL) << 24)
                | ((head[RATE_OFFSET + 5] & 0xFFL) << 16) | ((head[RATE_OFFSET + 6] & 0xFFL) << 8)
                | (head[RATE_OFFSET + 7] & 0xFFL);
        if (rate <= 0 || samples <= 0) return UNKNOWN;
        return samples * MILLIS_PER_SECOND / rate;
    }
}
