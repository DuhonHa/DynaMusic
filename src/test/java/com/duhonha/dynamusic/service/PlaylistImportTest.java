package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.model.PlaylistItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaylistImportTest {

    @TempDir Path dir;

    @Test
    void missingTracksAreKeptAndCounted() throws IOException {
        Path library = Files.createDirectories(dir.resolve("D/Music/Album"));
        Path found = Files.createFile(library.resolve("01 Here.flac"));
        File playlist = Files.writeString(dir.resolve("Session.m3u8"), """
                #EXTM3U
                #EXTINF:-1,Here
                E:\\Musica\\Album\\01 Here.flac
                #EXTINF:-1,Gone
                E:\\Musica\\Album\\02 Gone.flac
                """).toFile();

        PlaylistImport.Result result = PlaylistImport.readAll(List.of(playlist), Optional.of(dir.resolve("D/Music")))
                .get(0);

        assertEquals("Session", result.suggestedName());
        assertEquals(2, result.total());
        assertEquals(1, result.found());
        assertEquals(List.of("Gone"), result.missing());
        PlaylistItem kept = result.items().get(0);
        assertEquals(found.toString(), kept.getPath());
        assertNull(kept.getTitle());
        assertEquals("E:\\Musica\\Album\\02 Gone.flac", result.items().get(1).getPath());
        assertEquals("Gone", result.items().get(1).getTitle());
    }

    @Test
    void missingPathFallsBackToTheEntryTitle() throws IOException {
        Path album = Files.createDirectories(dir.resolve("Music/Some Artist/Album"));
        Path song = Files.createFile(album.resolve("03 Real Song.flac"));
        File playlist = Files.writeString(dir.resolve("Mix.m3u8"), """
                #EXTM3U
                #EXTINF:215,Some Artist - Real Song
                C:\\Other\\track7.mp3
                """).toFile();

        PlaylistImport.Result result = PlaylistImport.readAll(List.of(playlist), Optional.of(dir.resolve("Music")))
                .get(0);

        assertEquals(1, result.found());
        assertEquals(song.toString(), result.items().get(0).getPath());
    }

    @Test
    void tracksNextToThePlaylistAreFoundWithoutALibrary() throws IOException {
        Path folder = Files.createDirectories(dir.resolve("Shared/Songs"));
        Files.createFile(folder.resolve("a.flac"));
        File playlist = Files.writeString(dir.resolve("Shared/list.m3u"), "C:\\Elsewhere\\Songs\\a.flac\n").toFile();

        PlaylistImport.Result result = PlaylistImport.readAll(List.of(playlist), Optional.empty()).get(0);

        assertEquals(1, result.found());
    }

    @Test
    void playlistWithoutEntriesIsNotImported() throws IOException {
        File empty = Files.writeString(dir.resolve("empty.m3u8"), "#EXTM3U\n").toFile();

        PlaylistImport.Result result = PlaylistImport.readAll(List.of(empty), Optional.empty()).get(0);

        assertTrue(result.failed());
        assertEquals(PlaylistImport.EMPTY, result.error());
    }

    @Test
    void unreadableFileIsReportedNotThrown() {
        File ghost = dir.resolve("ghost.m3u8").toFile();

        PlaylistImport.Result result = PlaylistImport.readAll(List.of(ghost), Optional.empty()).get(0);

        assertTrue(result.failed());
        assertEquals(0, result.total());
    }
}
