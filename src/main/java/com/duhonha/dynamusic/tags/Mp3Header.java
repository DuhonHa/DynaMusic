package com.duhonha.dynamusic.tags;

import java.io.IOException;

final class Mp3Header {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static final int ID3_HEADER_BYTES = 10;
    private static final int ID3_FOOTER_BYTES = 10;
    private static final int ID3V1_BYTES = 128;
    private static final int SCAN_BYTES = 8192;
    private static final int FRAME_BYTES = 4;
    private static final int XING_FRAMES_FLAG = 1;
    private static final int VBRI_OFFSET = 36;
    private static final int VBRI_FRAMES_OFFSET = 14;
    private static final int VERSION_1 = 3;
    private static final int VERSION_RESERVED = 1;
    private static final int LAYER_3 = 1;
    private static final int MONO = 3;
    private static final int FOOTER_FLAG = 0x10;
    private static final int[] BITRATES_V1 = {0, 32, 40, 48, 56, 64, 80, 96, 112, 128, 160, 192, 224, 256, 320};
    private static final int[] BITRATES_V2 = {0, 8, 16, 24, 32, 40, 48, 56, 64, 80, 96, 112, 128, 144, 160};
    private static final int[] RATES_V1 = {44_100, 48_000, 32_000};
    private static final int[] RATES_V2 = {22_050, 24_000, 16_000};
    private static final int[] RATES_V25 = {11_025, 12_000, 8_000};
    private static final long MILLIS_PER_SECOND = 1000;

    private Mp3Header() {
    }

    private record Frame(boolean mpeg1, boolean mono, boolean crc, int bitrate, int rate) {
        int samples() {
            return mpeg1 ? 1152 : 576;
        }

        int sideInfo() {
            if (mpeg1) return mono ? 17 : 32;
            return mono ? 9 : 17;
        }
    }

    static long millis(ByteSource source) throws IOException {
        long length = source.length();
        long start = audioStart(source, length);
        if (start < 0) return UNKNOWN;
        int window = (int) Math.min(SCAN_BYTES, length - start);
        if (window < FRAME_BYTES) return UNKNOWN;
        byte[] data = new byte[window];
        source.readAt(start, data, window);
        for (int i = 0; i + FRAME_BYTES <= window; i++) {
            Frame frame = parse(data, i);
            if (frame == null) continue;
            long frames = totalFrames(data, i, frame);
            if (frames > 0) return frames * frame.samples() * MILLIS_PER_SECOND / frame.rate();
            return constantBitrate(source, length, start + i, frame);
        }
        return UNKNOWN;
    }

    private static long audioStart(ByteSource source, long length) throws IOException {
        if (length < FRAME_BYTES) return -1;
        byte[] head = new byte[ID3_HEADER_BYTES];
        if (length < ID3_HEADER_BYTES) return 0;
        source.readAt(0, head, ID3_HEADER_BYTES);
        if (!Bytes.startsWith(head, 0, "ID3") || !Bytes.isSynchsafe(head, 6)) return 0;
        long size = ID3_HEADER_BYTES + Bytes.synchsafe32(head, 6);
        if ((head[5] & FOOTER_FLAG) != 0) size += ID3_FOOTER_BYTES;
        return size < length ? size : -1;
    }

    private static Frame parse(byte[] data, int offset) {
        int b1 = data[offset] & 0xFF;
        int b2 = data[offset + 1] & 0xFF;
        int b3 = data[offset + 2] & 0xFF;
        int b4 = data[offset + 3] & 0xFF;
        if (b1 != 0xFF || (b2 & 0xE0) != 0xE0) return null;
        int version = (b2 >> 3) & 3;
        if (version == VERSION_RESERVED || ((b2 >> 1) & 3) != LAYER_3) return null;
        int bitrateIndex = b3 >> 4;
        int rateIndex = (b3 >> 2) & 3;
        if (bitrateIndex == 0 || bitrateIndex == 15 || rateIndex == 3) return null;
        boolean mpeg1 = version == VERSION_1;
        int[] rates = mpeg1 ? RATES_V1 : version == 2 ? RATES_V2 : RATES_V25;
        int bitrate = (mpeg1 ? BITRATES_V1 : BITRATES_V2)[bitrateIndex] * 1000;
        return new Frame(mpeg1, (b4 >> 6) == MONO, (b2 & 1) == 0, bitrate, rates[rateIndex]);
    }

    private static long totalFrames(byte[] data, int frameStart, Frame frame) {
        int xing = frameStart + FRAME_BYTES + (frame.crc() ? 2 : 0) + frame.sideInfo();
        if (xing + 12 <= data.length
                && (Bytes.startsWith(data, xing, "Xing") || Bytes.startsWith(data, xing, "Info"))
                && (data[xing + 7] & XING_FRAMES_FLAG) != 0) {
            return Bytes.u32be(data, xing + 8);
        }
        int vbri = frameStart + VBRI_OFFSET;
        if (vbri + VBRI_FRAMES_OFFSET + 4 <= data.length && Bytes.startsWith(data, vbri, "VBRI")) {
            return Bytes.u32be(data, vbri + VBRI_FRAMES_OFFSET);
        }
        return 0;
    }

    private static long constantBitrate(ByteSource source, long length, long frameStart, Frame frame)
            throws IOException {
        long end = length;
        if (length - frameStart > ID3V1_BYTES) {
            byte[] tag = new byte[3];
            source.readAt(length - ID3V1_BYTES, tag, 3);
            if (Bytes.startsWith(tag, 0, "TAG")) end -= ID3V1_BYTES;
        }
        long audio = end - frameStart;
        if (audio <= 0) return UNKNOWN;
        return audio * 8 * MILLIS_PER_SECOND / frame.bitrate();
    }
}
