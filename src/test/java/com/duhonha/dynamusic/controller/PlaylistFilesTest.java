package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaylistFilesTest {

    @Test
    void exportAddsTheExtensionWhenTheNameHasNone() {
        assertEquals("Boss fight.m3u8", PlaylistExport.withExtension(new File("Boss fight")).getName());
    }

    @Test
    void exportKeepsAPlaylistExtensionTheUserTyped() {
        assertEquals("mix.m3u", PlaylistExport.withExtension(new File("mix.m3u")).getName());
        assertEquals("mix.M3U8", PlaylistExport.withExtension(new File("mix.M3U8")).getName());
    }

    @Test
    void startsInTheLastPlaylistFolder(@TempDir Path temp) throws Exception {
        Path last = Files.createDirectory(temp.resolve("exports"));
        SessionConfig session = new SessionConfig();
        session.setLastPlaylistFolderPath(last.toString());
        session.setLibraryRoot(temp.toString());

        assertEquals(Optional.of(last.toFile()), PlaylistFiles.initialFolder(session));
    }

    @Test
    void fallsBackToTheLibraryWhenTheLastFolderIsGone(@TempDir Path temp) {
        SessionConfig session = new SessionConfig();
        session.setLastPlaylistFolderPath(temp.resolve("deleted").toString());
        session.setLibraryRoot(temp.toString());

        assertEquals(Optional.of(temp.toFile()), PlaylistFiles.initialFolder(session));
    }

    @Test
    void hasNoInitialFolderWithoutAnyKnownFolder() {
        assertTrue(PlaylistFiles.initialFolder(new SessionConfig()).isEmpty());
    }
}
