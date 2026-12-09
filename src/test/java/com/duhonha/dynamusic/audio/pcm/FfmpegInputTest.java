package com.duhonha.dynamusic.audio.pcm;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FfmpegInputTest {

    private static void assertLocalOnlyInput(List<String> command, String path) {
        int input = command.indexOf("-i");
        assertEquals(path, command.get(input + 1));
        assertEquals("-protocol_whitelist", command.get(input - 2));
        assertEquals("file,pipe", command.get(input - 1));
    }

    @Test
    void localFileLimitsFfmpegToLocalFilesAndPipes() {
        assertEquals(List.of("-protocol_whitelist", "file,pipe", "-i", "C:\\music\\song.ogg"),
                FfmpegInput.localFile("C:\\music\\song.ogg"));
    }

    @Test
    void theConverterReadsOnlyLocalInput() {
        File source = new File("C:\\music\\song.ogg");
        assertLocalOnlyInput(FfmpegConverter.arguments("ffmpeg", source, Path.of("out.wav")), source.getPath());
    }

    @Test
    void theGainProbeReadsOnlyLocalInput() {
        File source = new File("C:\\music\\song.ogg");
        assertLocalOnlyInput(FfmpegGainProbe.arguments("ffmpeg", source), source.getPath());
    }
}
