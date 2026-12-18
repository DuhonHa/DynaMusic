package com.duhonha.dynamusic.tags;

import java.io.IOException;

final class WavHeader {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static final int RIFF_HEADER_BYTES = 12;
    private static final int CHUNK_HEADER_BYTES = 8;
    private static final int FMT_BYTES = 16;
    private static final int BYTE_RATE_OFFSET = 8;
    private static final int MAX_CHUNKS = 64;
    private static final long UNSET_SIZE = 0xFFFFFFFFL;
    private static final long MILLIS_PER_SECOND = 1000;

    private WavHeader() {
    }

    static long millis(ByteSource source) throws IOException {
        long length = source.length();
        if (length < RIFF_HEADER_BYTES + CHUNK_HEADER_BYTES) return UNKNOWN;
        byte[] riff = new byte[RIFF_HEADER_BYTES];
        source.readAt(0, riff, RIFF_HEADER_BYTES);
        boolean wrapped = Bytes.startsWith(riff, 0, "RIFF") || Bytes.startsWith(riff, 0, "RF64");
        if (!wrapped || !Bytes.startsWith(riff, 8, "WAVE")) return UNKNOWN;
        long byteRate = 0;
        long position = RIFF_HEADER_BYTES;
        byte[] header = new byte[CHUNK_HEADER_BYTES];
        for (int chunk = 0; chunk < MAX_CHUNKS && position + CHUNK_HEADER_BYTES <= length; chunk++) {
            source.readAt(position, header, CHUNK_HEADER_BYTES);
            long size = Bytes.u32le(header, 4);
            long body = position + CHUNK_HEADER_BYTES;
            if (Bytes.startsWith(header, 0, "fmt ")) {
                if (size < FMT_BYTES || body + FMT_BYTES > length) return UNKNOWN;
                byte[] format = new byte[FMT_BYTES];
                source.readAt(body, format, FMT_BYTES);
                byteRate = Bytes.u32le(format, BYTE_RATE_OFFSET);
            } else if (Bytes.startsWith(header, 0, "data")) {
                if (byteRate <= 0) return UNKNOWN;
                long available = length - body;
                long bytes = size == UNSET_SIZE || size == 0 || size > available ? available : size;
                return bytes <= 0 ? UNKNOWN : bytes * MILLIS_PER_SECOND / byteRate;
            }
            position = body + size + (size & 1);
        }
        return UNKNOWN;
    }
}
