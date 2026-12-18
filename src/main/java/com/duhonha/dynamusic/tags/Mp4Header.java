package com.duhonha.dynamusic.tags;

import java.io.IOException;

final class Mp4Header {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static final int BOX_HEADER_BYTES = 8;
    private static final int LARGE_HEADER_BYTES = 16;
    private static final int MVHD_BYTES = 32;
    private static final int MVHD_V1_BYTES = 40;
    private static final int MAX_BOXES = 256;
    private static final long MILLIS_PER_SECOND = 1000;

    private Mp4Header() {
    }

    static long millis(ByteSource source) throws IOException {
        long length = source.length();
        long moov = find(source, 0, length, "moov");
        if (moov < 0) return UNKNOWN;
        long moovEnd = Math.min(length, moov + boxSize(source, moov, length));
        long mvhd = find(source, moov + headerBytes(source, moov), moovEnd, "mvhd");
        if (mvhd < 0) return UNKNOWN;
        return mvhdMillis(source, mvhd + headerBytes(source, mvhd), length);
    }

    private static long mvhdMillis(ByteSource source, long body, long length) throws IOException {
        if (body + MVHD_BYTES > length) return UNKNOWN;
        byte[] head = new byte[MVHD_V1_BYTES];
        int count = (int) Math.min(MVHD_V1_BYTES, length - body);
        source.readAt(body, head, count);
        long timescale;
        long duration;
        if (head[0] == 1) {
            if (count < MVHD_V1_BYTES) return UNKNOWN;
            timescale = Bytes.u32be(head, 20);
            duration = Bytes.u64be(head, 24);
        } else {
            timescale = Bytes.u32be(head, 12);
            duration = Bytes.u32be(head, 16);
        }
        if (timescale <= 0 || duration <= 0 || duration > Long.MAX_VALUE / MILLIS_PER_SECOND) return UNKNOWN;
        return duration * MILLIS_PER_SECOND / timescale;
    }

    private static long find(ByteSource source, long from, long to, String type) throws IOException {
        long position = from;
        byte[] header = new byte[BOX_HEADER_BYTES];
        for (int box = 0; box < MAX_BOXES && position + BOX_HEADER_BYTES <= to; box++) {
            source.readAt(position, header, BOX_HEADER_BYTES);
            long size = boxSize(source, position, to);
            if (size < BOX_HEADER_BYTES) return -1;
            if (Bytes.startsWith(header, 4, type)) return position;
            position += size;
        }
        return -1;
    }

    private static long boxSize(ByteSource source, long position, long limit) throws IOException {
        byte[] header = new byte[LARGE_HEADER_BYTES];
        int count = (int) Math.min(LARGE_HEADER_BYTES, limit - position);
        if (count < BOX_HEADER_BYTES) return 0;
        source.readAt(position, header, count);
        long size = Bytes.u32be(header, 0);
        if (size == 0) return limit - position;
        if (size == 1) return count < LARGE_HEADER_BYTES ? 0 : Bytes.u64be(header, 8);
        return size;
    }

    private static int headerBytes(ByteSource source, long position) throws IOException {
        byte[] size = new byte[4];
        source.readAt(position, size, 4);
        return Bytes.u32be(size, 0) == 1 ? LARGE_HEADER_BYTES : BOX_HEADER_BYTES;
    }
}
