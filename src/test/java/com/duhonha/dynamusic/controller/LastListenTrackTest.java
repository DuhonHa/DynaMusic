package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LastListenTrackTest {

    @TempDir
    Path dir;

    private File song(String name) throws IOException {
        return Files.createFile(dir.resolve(name)).toFile();
    }

    @Test
    void aRestoredPlaylistTrackShowsPausedUnderItsPlaylist() throws IOException {
        File file = song("Last Song.flac");
        LastListenTrack last = new LastListenTrack();

        last.restore(file.getPath(), "Road trip");

        NowPlaying shown = last.placeholder().orElseThrow();
        assertEquals(NowPlayingSource.PLAYLIST, shown.source());
        assertEquals("Road trip", shown.sourceName());
        assertEquals("Last Song", shown.title());
        assertFalse(shown.playing());
    }

    @Test
    void aMissingFileRestoresNothing() {
        LastListenTrack last = new LastListenTrack();

        last.restore(dir.resolve("gone.flac").toString(), null);

        assertTrue(last.placeholder().isEmpty());
        assertTrue(last.takePending().isEmpty());
        assertNull(last.path());
    }

    @Test
    void takingThePendingTrackClearsThePlaceholder() throws IOException {
        File file = song("a.flac");
        LastListenTrack last = new LastListenTrack();
        last.restore(file.getPath(), null);

        LastListenTrack.Resume resume = last.takePending().orElseThrow();

        assertEquals(file, resume.file());
        assertNull(resume.playlist());
        assertTrue(last.placeholder().isEmpty());
    }

    @Test
    void rememberKeepsOnlyPlayingListenTracks() throws IOException {
        File file = song("b.flac");
        LastListenTrack last = new LastListenTrack();

        assertFalse(last.remember(new NowPlaying(NowPlayingSource.MOOD, "RAGED", "x", "", file, true), null));
        assertFalse(last.remember(new NowPlaying(NowPlayingSource.ON_DEMAND, "", "x", "", file, false), null));
        assertTrue(last.remember(new NowPlaying(NowPlayingSource.PLAYLIST, "Mix", "x", "", file, true), "Mix"));
        assertFalse(last.remember(new NowPlaying(NowPlayingSource.PLAYLIST, "Mix", "x", "", file, true), "Mix"));

        assertEquals(file.getPath(), last.path());
        assertEquals("Mix", last.playlist());
    }

    @Test
    void playingSomethingElseDropsTheRestoredPlaceholder() throws IOException {
        File restored = song("old.flac");
        File other = song("new.flac");
        LastListenTrack last = new LastListenTrack();
        last.restore(restored.getPath(), null);

        last.remember(new NowPlaying(NowPlayingSource.ON_DEMAND, "", "new", "", other, true), null);

        assertTrue(last.placeholder().isEmpty());
        assertEquals(other.getPath(), last.path());
    }
}
