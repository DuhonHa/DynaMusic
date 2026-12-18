package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.tags.TrackTags;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FolderTrackTextTest {

    private static final File FILE = new File("music", "01 - song.flac");

    @Test
    void showsNumberAndTitle() {
        TrackTags tags = new TrackTags("Song", "Artist", "Album", 3, "", false);
        assertEquals("3 · Song", FolderTrackText.label(FILE, Optional.of(tags)));
    }

    @Test
    void omitsMissingNumber() {
        TrackTags tags = new TrackTags("Song", "", "", 0, "", false);
        assertEquals("Song", FolderTrackText.label(FILE, Optional.of(tags)));
    }

    @Test
    void fallsBackToFileNameWithoutTitle() {
        assertEquals("01 - song.flac", FolderTrackText.label(FILE, Optional.empty()));
        assertEquals("01 - song.flac", FolderTrackText.label(FILE, Optional.of(TrackTags.EMPTY)));
    }

    @Test
    void titleIsEmptyWhenUnknown() {
        assertEquals("", FolderTrackText.title(Optional.empty()));
    }
}
