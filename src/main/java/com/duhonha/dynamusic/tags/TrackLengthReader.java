package com.duhonha.dynamusic.tags;

import com.duhonha.dynamusic.audio.AudioFormat;

import java.io.File;
import java.io.IOException;
import java.util.Optional;
import java.util.function.ToLongFunction;

final class TrackLengthReader {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private final ToLongFunction<File> fallback;

    TrackLengthReader(ToLongFunction<File> fallback) {
        this.fallback = fallback;
    }

    static TrackLengthReader withFfmpeg() {
        return new TrackLengthReader(FfmpegDuration::millis);
    }

    long millis(File file) {
        long header = fromHeader(file);
        if (header > 0) return header;
        Optional<AudioFormat> format = AudioFormat.fromFile(file);
        if (format.isEmpty() || !file.isFile()) return header;
        long probed = fallback.applyAsLong(file);
        return probed > 0 ? probed : UNKNOWN;
    }

    private static long fromHeader(File file) {
        Optional<AudioFormat> format = AudioFormat.fromFile(file);
        if (format.isEmpty()) return UNKNOWN;
        try (ByteSource source = ByteSource.ofFile(file)) {
            return millis(format.get(), source);
        } catch (IOException | RuntimeException unreadable) {
            return UNKNOWN;
        }
    }

    static long millis(AudioFormat format, ByteSource source) throws IOException {
        return switch (format) {
            case FLAC -> FlacStreamInfo.millis(source);
            case WAV -> WavHeader.millis(source);
            case AIFF -> AiffHeader.millis(source);
            case MP3 -> Mp3Header.millis(source);
            case M4A -> Mp4Header.millis(source);
            case OGG, OPUS -> OggHeader.millis(source);
            default -> UNKNOWN;
        };
    }
}
