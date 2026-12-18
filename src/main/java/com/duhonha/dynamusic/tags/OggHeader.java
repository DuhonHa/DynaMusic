package com.duhonha.dynamusic.tags;

import java.io.IOException;

final class OggHeader {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static final int PAGE_HEADER_BYTES = 27;
    private static final int SEGMENTS_OFFSET = 26;
    private static final int GRANULE_OFFSET = 6;
    private static final int IDENTIFICATION_BYTES = 19;
    private static final int VORBIS_RATE_OFFSET = 12;
    private static final int OPUS_PRE_SKIP_OFFSET = 10;
    private static final int OPUS_RATE = 48_000;
    private static final int TAIL_BYTES = 65_536;
    private static final long MILLIS_PER_SECOND = 1000;

    private OggHeader() {
    }

    static long millis(ByteSource source) throws IOException {
        long length = source.length();
        if (length < PAGE_HEADER_BYTES + IDENTIFICATION_BYTES) return UNKNOWN;
        byte[] first = new byte[PAGE_HEADER_BYTES + 255 + IDENTIFICATION_BYTES];
        int count = (int) Math.min(first.length, length);
        source.readAt(0, first, count);
        if (!Bytes.startsWith(first, 0, "OggS")) return UNKNOWN;
        int payload = PAGE_HEADER_BYTES + (first[SEGMENTS_OFFSET] & 0xFF);
        if (payload + IDENTIFICATION_BYTES > count) return UNKNOWN;
        long rate;
        long preSkip = 0;
        if (Bytes.startsWith(first, payload, "OpusHead")) {
            rate = OPUS_RATE;
            preSkip = Bytes.u16le(first, payload + OPUS_PRE_SKIP_OFFSET);
        } else if (first[payload] == 1 && Bytes.startsWith(first, payload + 1, "vorbis")) {
            rate = Bytes.u32le(first, payload + VORBIS_RATE_OFFSET);
        } else {
            return UNKNOWN;
        }
        long granule = lastGranule(source, length);
        if (rate <= 0 || granule <= preSkip) return UNKNOWN;
        return (granule - preSkip) * MILLIS_PER_SECOND / rate;
    }

    private static long lastGranule(ByteSource source, long length) throws IOException {
        int window = (int) Math.min(TAIL_BYTES, length);
        byte[] tail = new byte[window];
        source.readAt(length - window, tail, window);
        for (int i = window - PAGE_HEADER_BYTES; i >= 0; i--) {
            if (!Bytes.startsWith(tail, i, "OggS")) continue;
            long granule = Bytes.u64le(tail, i + GRANULE_OFFSET);
            if (granule >= 0) return granule;
        }
        return UNKNOWN;
    }
}
