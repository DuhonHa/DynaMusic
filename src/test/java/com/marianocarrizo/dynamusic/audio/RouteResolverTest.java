package com.marianocarrizo.dynamusic.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RouteResolverTest {

    @TempDir Path dir;

    private final RouteResolver resolver = new RouteResolver();

    private File write(String name, byte[] bytes) throws IOException {
        return Files.write(dir.resolve(name), bytes).toFile();
    }

    private PlaybackRoute route(File file) {
        return resolver.resolve(file).orElseThrow();
    }

    @Test
    void sixteenAndTwentyFourBitWavStreamAsIs() throws IOException {
        assertEquals(PlaybackRoute.NATIVE, route(write("cd.wav", AudioFixtures.wav(16, 44100, 2, false))));
        assertEquals(PlaybackRoute.NATIVE, route(write("studio.wav", AudioFixtures.wav(24, 96000, 2, false))));
    }

    @Test
    void highRatePcmStreamsAsIsAndTheOutputResamplesIt() throws IOException {
        assertEquals(PlaybackRoute.NATIVE, route(write("hires.wav", AudioFixtures.wav(24, 192000, 2, false))));
        assertEquals(PlaybackRoute.NATIVE, route(write("hires.aiff", AudioFixtures.aiff(24, 192000))));
        assertEquals(PlaybackRoute.NATIVE, route(write("hires.flac", AudioFixtures.flacHeader(192000, 24))));
    }

    @Test
    void flacStreamsAsIs() throws IOException {
        assertEquals(PlaybackRoute.NATIVE, route(write("normal.flac", AudioFixtures.flacHeader(44100, 16))));
    }

    @Test
    void samplesTheStreamCannotReadAreConvertedWithFfmpeg() throws IOException {
        assertEquals(PlaybackRoute.FFMPEG, route(write("deep.wav", AudioFixtures.wav(32, 44100, 2, false))));
    }

    @Test
    void unreadablePcmFilesGoThroughFfmpeg() {
        assertEquals(PlaybackRoute.FFMPEG, route(dir.resolve("missing.wav").toFile()));
    }

    @Test
    void compressedFormatsAreConvertedWithFfmpeg() throws IOException {
        assertEquals(PlaybackRoute.FFMPEG, route(new File("a.mp3")));
        assertEquals(PlaybackRoute.FFMPEG, route(new File("a.ogg")));
        assertEquals(PlaybackRoute.FFMPEG, route(write("a.m4a", AudioFixtures.m4a("mp4a", false))));
        assertEquals(PlaybackRoute.FFMPEG, route(write("b.m4a", AudioFixtures.m4a("alac", true))));
        assertTrue(resolver.resolve(new File("a.txt")).isEmpty());
    }
}