package com.duhonha.dynamusic.tags;

import com.duhonha.dynamusic.audio.AudioFormat;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HeaderLengthTest {

    private static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static byte[] ascii(String text) {
        return text.getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] le16(int value) {
        return new byte[] {(byte) value, (byte) (value >> 8)};
    }

    private static byte[] be16(int value) {
        return new byte[] {(byte) (value >> 8), (byte) value};
    }

    private static byte[] le64(long value) {
        byte[] bytes = new byte[8];
        for (int i = 0; i < 8; i++) bytes[i] = (byte) (value >> (8 * i));
        return bytes;
    }

    private static byte[] be64(long value) {
        byte[] bytes = new byte[8];
        for (int i = 0; i < 8; i++) bytes[7 - i] = (byte) (value >> (8 * i));
        return bytes;
    }

    private static byte[] wav(int byteRate, int dataBytes, int actualData) {
        return TagFixtures.concat(ascii("RIFF"), TagFixtures.u32le(36 + actualData), ascii("WAVE"),
                ascii("fmt "), TagFixtures.u32le(16), le16(1), le16(2), TagFixtures.u32le(44_100),
                TagFixtures.u32le(byteRate), le16(4), le16(16), ascii("data"), TagFixtures.u32le(dataBytes),
                new byte[actualData]);
    }

    @Test
    void wavLengthFromByteRate() throws IOException {
        assertEquals(2_000, WavHeader.millis(ByteSource.ofBytes(wav(176_400, 352_800, 352_800))));
    }

    @Test
    void wavWithUnsetDataSizeUsesRemainingBytes() throws IOException {
        assertEquals(1_000, WavHeader.millis(ByteSource.ofBytes(wav(176_400, 0xFFFFFFFF, 176_400))));
    }

    @Test
    void wavGarbageIsUnknown() throws IOException {
        assertEquals(UNKNOWN, WavHeader.millis(ByteSource.ofBytes(new byte[64])));
        assertEquals(UNKNOWN, WavHeader.millis(ByteSource.ofBytes(new byte[5])));
        assertEquals(UNKNOWN, WavHeader.millis(ByteSource.ofBytes(wav(0, 100, 100))));
    }

    @Test
    void wavTruncatedBeforeDataIsUnknown() throws IOException {
        byte[] full = wav(176_400, 100, 0);
        byte[] cut = java.util.Arrays.copyOf(full, 30);
        assertEquals(UNKNOWN, WavHeader.millis(ByteSource.ofBytes(cut)));
    }

    private static byte[] aiff(long frames, int exponent, long mantissa) {
        return TagFixtures.concat(ascii("FORM"), TagFixtures.u32be(100), ascii("AIFF"), ascii("COMM"),
                TagFixtures.u32be(18), be16(2), TagFixtures.u32be(frames), be16(16), be16(exponent),
                be64(mantissa));
    }

    @Test
    void aiffLengthFromFramesAndExtendedRate() throws IOException {
        long mantissa44100 = 44_100L << 48;
        assertEquals(3_000, AiffHeader.millis(ByteSource.ofBytes(aiff(132_300, 0x400E, mantissa44100))));
    }

    @Test
    void aiffGarbageIsUnknown() throws IOException {
        assertEquals(UNKNOWN, AiffHeader.millis(ByteSource.ofBytes(new byte[64])));
        assertEquals(UNKNOWN, AiffHeader.millis(ByteSource.ofBytes(aiff(100, 0, 0))));
        assertEquals(UNKNOWN, AiffHeader.millis(ByteSource.ofBytes(aiff(0, 0x400E, 44_100L << 48))));
        assertEquals(UNKNOWN, AiffHeader.millis(ByteSource.ofBytes(new byte[3])));
    }

    private static byte[] mp3Frame(int headerB3, int headerB4, int length, byte[] body) {
        byte[] frame = new byte[length];
        frame[0] = (byte) 0xFF;
        frame[1] = (byte) 0xFB;
        frame[2] = (byte) headerB3;
        frame[3] = (byte) headerB4;
        System.arraycopy(body, 0, frame, 36, body.length);
        return frame;
    }

    @Test
    void mp3LengthFromXingFrameCount() throws IOException {
        byte[] xing = TagFixtures.concat(ascii("Xing"), TagFixtures.u32be(1), TagFixtures.u32be(1000));
        byte[] data = mp3Frame(0x90, 0x00, 417, xing);
        assertEquals(26_122, Mp3Header.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void mp3LengthFromVbriFrameCount() throws IOException {
        byte[] vbri = new byte[18];
        System.arraycopy(ascii("VBRI"), 0, vbri, 0, 4);
        System.arraycopy(TagFixtures.u32be(2000), 0, vbri, 14, 4);
        byte[] data = mp3Frame(0x90, 0x00, 417, vbri);
        assertEquals(52_244, Mp3Header.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void mp3ConstantBitrateFromFileSize() throws IOException {
        byte[] data = mp3Frame(0x90, 0x00, 160_000, new byte[0]);
        assertEquals(10_000, Mp3Header.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void mp3SkipsId3v2Tag() throws IOException {
        byte[] tag = TagFixtures.concat(ascii("ID3"), new byte[] {3, 0, 0}, TagFixtures.synchsafe(100),
                new byte[100]);
        byte[] data = TagFixtures.concat(tag, mp3Frame(0x90, 0x00, 160_000, new byte[0]));
        assertEquals(10_000, Mp3Header.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void mp3GarbageIsUnknown() throws IOException {
        assertEquals(UNKNOWN, Mp3Header.millis(ByteSource.ofBytes(new byte[2000])));
        assertEquals(UNKNOWN, Mp3Header.millis(ByteSource.ofBytes(new byte[2])));
        assertEquals(UNKNOWN, Mp3Header.millis(ByteSource.ofBytes(new byte[0])));
        byte[] hugeTag = TagFixtures.concat(ascii("ID3"), new byte[] {3, 0, 0}, TagFixtures.synchsafe(1_000_000));
        assertEquals(UNKNOWN, Mp3Header.millis(ByteSource.ofBytes(hugeTag)));
    }

    private static byte[] box(String type, byte[]... children) {
        byte[] body = TagFixtures.concat(children);
        return TagFixtures.concat(TagFixtures.u32be(8 + body.length), ascii(type), body);
    }

    private static byte[] mvhd(long timescale, long duration) {
        byte[] body = TagFixtures.concat(new byte[4], TagFixtures.u32be(0), TagFixtures.u32be(0),
                TagFixtures.u32be(timescale), TagFixtures.u32be(duration), new byte[80]);
        return box("mvhd", body);
    }

    @Test
    void mp4LengthFromMvhdAfterLeadingBoxes() throws IOException {
        byte[] data = TagFixtures.concat(box("ftyp", ascii("M4A ")), box("mdat", new byte[500]),
                box("moov", mvhd(44_100, 44_100L * 200)));
        assertEquals(200_000, Mp4Header.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void mp4Version1UsesSixtyFourBitDuration() throws IOException {
        byte[] body = TagFixtures.concat(new byte[] {1, 0, 0, 0}, be64(0), be64(0), TagFixtures.u32be(1000),
                be64(90_000), new byte[60]);
        byte[] data = TagFixtures.concat(box("ftyp", ascii("M4A ")), box("moov", box("mvhd", body)));
        assertEquals(90_000, Mp4Header.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void mp4GarbageIsUnknown() throws IOException {
        assertEquals(UNKNOWN, Mp4Header.millis(ByteSource.ofBytes(new byte[64])));
        assertEquals(UNKNOWN, Mp4Header.millis(ByteSource.ofBytes(new byte[4])));
        assertEquals(UNKNOWN, Mp4Header.millis(ByteSource.ofBytes(box("moov", mvhd(0, 100)))));
        byte[] oversized = TagFixtures.concat(TagFixtures.u32be(0x7FFFFFFF), ascii("moov"), new byte[8]);
        assertEquals(UNKNOWN, Mp4Header.millis(ByteSource.ofBytes(oversized)));
    }

    private static byte[] oggPage(long granule, byte[] payload) {
        ByteArrayOutputStream page = new ByteArrayOutputStream();
        page.writeBytes(ascii("OggS"));
        page.write(0);
        page.write(0);
        page.writeBytes(le64(granule));
        page.writeBytes(new byte[12]);
        page.write(1);
        page.write(payload.length);
        page.writeBytes(payload);
        return page.toByteArray();
    }

    private static byte[] vorbisId(int rate) {
        return TagFixtures.concat(new byte[] {1}, ascii("vorbis"), TagFixtures.u32le(0), new byte[] {2},
                TagFixtures.u32le(rate), new byte[8]);
    }

    private static byte[] opusHead(int preSkip) {
        return TagFixtures.concat(ascii("OpusHead"), new byte[] {1, 2}, le16(preSkip), TagFixtures.u32le(44_100),
                new byte[3]);
    }

    @Test
    void oggVorbisLengthFromLastGranule() throws IOException {
        byte[] data = TagFixtures.concat(oggPage(0, vorbisId(44_100)), oggPage(1000, new byte[20]),
                oggPage(44_100L * 12, new byte[20]));
        assertEquals(12_000, OggHeader.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void oggOpusSubtractsPreSkipAtFortyEightKilohertz() throws IOException {
        byte[] data = TagFixtures.concat(oggPage(0, opusHead(312)), oggPage(48_000L * 30 + 312, new byte[20]));
        assertEquals(30_000, OggHeader.millis(ByteSource.ofBytes(data)));
    }

    @Test
    void oggGarbageIsUnknown() throws IOException {
        assertEquals(UNKNOWN, OggHeader.millis(ByteSource.ofBytes(new byte[200])));
        assertEquals(UNKNOWN, OggHeader.millis(ByteSource.ofBytes(new byte[10])));
        assertEquals(UNKNOWN, OggHeader.millis(ByteSource.ofBytes(oggPage(0, vorbisId(44_100)))));
        byte[] unset = TagFixtures.concat(oggPage(0, vorbisId(44_100)), oggPage(-1, new byte[20]));
        assertEquals(UNKNOWN, OggHeader.millis(ByteSource.ofBytes(unset)));
        byte[] unknownCodec = TagFixtures.concat(oggPage(0, new byte[30]), oggPage(5000, new byte[20]));
        assertEquals(UNKNOWN, OggHeader.millis(ByteSource.ofBytes(unknownCodec)));
    }

    @Test
    void ffmpegOutputIsParsed() {
        assertEquals(201_450, FfmpegDuration.parse("  Duration: 00:03:21.45, start: 0.0, bitrate: 128 kb/s"));
        assertEquals(3_723_000, FfmpegDuration.parse("Duration: 01:02:03, start"));
        assertEquals(UNKNOWN, FfmpegDuration.parse("Duration: N/A, bitrate: N/A"));
        assertEquals(UNKNOWN, FfmpegDuration.parse("Duration: 00:00:00.00"));
        assertEquals(UNKNOWN, FfmpegDuration.parse(null));
    }

    @Test
    void readerFallsBackOnlyWhenHeaderIsUnknownAndFileExists() throws IOException {
        File file = File.createTempFile("length", ".m4a");
        try {
            AtomicInteger calls = new AtomicInteger();
            TrackLengthReader reader = new TrackLengthReader(unused -> {
                calls.incrementAndGet();
                return 42_000;
            });
            assertEquals(42_000, reader.millis(file));
            assertEquals(1, calls.get());
            java.nio.file.Files.write(file.toPath(), box("moov", mvhd(1000, 7000)));
            assertEquals(7_000, reader.millis(file));
            assertEquals(1, calls.get());
        } finally {
            file.delete();
        }
    }

    @Test
    void readerProbesUnreadableFlacButNeverUnsupportedOrMissingFiles() throws IOException {
        AtomicInteger calls = new AtomicInteger();
        TrackLengthReader reader = new TrackLengthReader(unused -> {
            calls.incrementAndGet();
            return 1;
        });
        assertEquals(UNKNOWN, reader.millis(new File("missing.mp3")));
        assertEquals(UNKNOWN, reader.millis(new File("notes.txt")));
        File flac = File.createTempFile("length", ".flac");
        try {
            assertEquals(1, reader.millis(flac));
        } finally {
            flac.delete();
        }
        assertEquals(1, calls.get());
        assertEquals(UNKNOWN, TrackLengthReader.millis(AudioFormat.WMA, ByteSource.ofBytes(new byte[8])));
    }
}
