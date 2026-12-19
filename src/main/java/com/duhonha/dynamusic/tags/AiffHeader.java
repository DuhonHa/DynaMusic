package com.duhonha.dynamusic.tags;

import java.io.IOException;

final class AiffHeader {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static final int FORM_HEADER_BYTES = 12;
    private static final int CHUNK_HEADER_BYTES = 8;
    private static final int COMM_BYTES = 18;
    private static final int FRAMES_OFFSET = 2;
    private static final int RATE_OFFSET = 8;
    private static final int EXPONENT_BIAS = 16383;
    private static final int EXPONENT_MASK = 0x7FFF;
    private static final int MANTISSA_BITS = 63;
    private static final int MAX_CHUNKS = 64;
    private static final long MILLIS_PER_SECOND = 1000;

    private AiffHeader() {
    }

    static long millis(ByteSource source) throws IOException {
        long length = source.length();
        if (length < FORM_HEADER_BYTES + CHUNK_HEADER_BYTES) return UNKNOWN;
        byte[] form = new byte[FORM_HEADER_BYTES];
        source.readAt(0, form, FORM_HEADER_BYTES);
        boolean aiff = form[8] == 0x41 && form[9] == 0x49 && form[10] == 0x46 && (form[11] == 0x46 || form[11] == 0x43);
        if (!Bytes.startsWith(form, 0, "FORM") || !aiff) return UNKNOWN;
        long position = FORM_HEADER_BYTES;
        byte[] header = new byte[CHUNK_HEADER_BYTES];
        for (int chunk = 0; chunk < MAX_CHUNKS && position + CHUNK_HEADER_BYTES <= length; chunk++) {
            source.readAt(position, header, CHUNK_HEADER_BYTES);
            long size = Bytes.u32be(header, 4);
            long body = position + CHUNK_HEADER_BYTES;
            if (Bytes.startsWith(header, 0, "COMM")) {
                if (size < COMM_BYTES || body + COMM_BYTES > length) return UNKNOWN;
                byte[] comm = new byte[COMM_BYTES];
                source.readAt(body, comm, COMM_BYTES);
                return millis(Bytes.u32be(comm, FRAMES_OFFSET), rate(comm, RATE_OFFSET));
            }
            position = body + size + (size & 1);
        }
        return UNKNOWN;
    }

    private static long millis(long frames, double rate) {
        if (frames <= 0 || rate < 1 || Double.isInfinite(rate)) return UNKNOWN;
        return (long) (frames * MILLIS_PER_SECOND / rate);
    }

    private static double rate(byte[] bytes, int offset) {
        int exponent = Bytes.u16be(bytes, offset) & EXPONENT_MASK;
        long mantissa = Bytes.u64be(bytes, offset + 2);
        if (exponent == 0 && mantissa == 0) return 0;
        if (exponent == EXPONENT_MASK) return Double.POSITIVE_INFINITY;
        return (mantissa >>> 1) * 2.0 * Math.pow(2, exponent - EXPONENT_BIAS - MANTISSA_BITS);
    }
}
