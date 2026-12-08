package com.marianocarrizo.dynamusic.audio;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import org.junit.jupiter.api.Test;

class PlaybackSupportTest {

    @Test
    void pcmFormatsPlayWithoutFfmpeg() {
        assertTrue(PlaybackSupport.isPlayable(new File("a.wav"), false));
        assertTrue(PlaybackSupport.isPlayable(new File("a.aiff"), false));
        assertTrue(PlaybackSupport.isPlayable(new File("a.flac"), false));
    }

    @Test
    void compressedFormatsNeedFfmpeg() {
        assertFalse(PlaybackSupport.isPlayable(new File("a.mp3"), false));
        assertFalse(PlaybackSupport.isPlayable(new File("a.m4a"), false));
        assertTrue(PlaybackSupport.isPlayable(new File("a.mp3"), true));
    }

    @Test
    void ffmpegFormatsNeedFfmpeg() {
        assertFalse(PlaybackSupport.isPlayable(new File("a.ogg"), false));
        assertFalse(PlaybackSupport.isPlayable(new File("a.opus"), false));
        assertTrue(PlaybackSupport.isPlayable(new File("a.ogg"), true));
    }

    @Test
    void unknownFilesAreNeverPlayable() {
        assertFalse(PlaybackSupport.isPlayable(new File("notes.txt"), true));
        assertFalse(PlaybackSupport.isPlayable(null, true));
    }
}
