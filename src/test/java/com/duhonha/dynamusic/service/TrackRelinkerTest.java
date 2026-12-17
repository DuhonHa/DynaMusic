package com.duhonha.dynamusic.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrackRelinkerTest {

    @TempDir Path dir;

    private Path track(String relative) throws IOException {
        Path file = dir.resolve(relative);
        Files.createDirectories(file.getParent());
        return Files.createFile(file);
    }

    @Test
    void existingAbsolutePathIsKept() throws IOException {
        Path song = track("Music/Album/01 Song.flac");
        TrackRelinker relinker = new TrackRelinker(List.of());

        assertEquals(Optional.of(song), relinker.resolve(song.toString(), null));
    }

    @Test
    void relativePathResolvesAgainstThePlaylistFolder() throws IOException {
        Path song = track("Music/Album/01 Song.flac");
        TrackRelinker relinker = new TrackRelinker(List.of());

        assertEquals(Optional.of(song.normalize()),
                relinker.resolve("../Album/01 Song.flac", dir.resolve("Music/Playlists")));
    }

    @Test
    void movedLibraryIsFoundByTheTailOfThePath() throws IOException {
        Path song = track("D/Music/Artist/Album/01 Song.flac");
        TrackRelinker relinker = new TrackRelinker(List.of(dir.resolve("D/Music")));

        assertEquals(Optional.of(song), relinker.resolve("E:\\Música\\Artist\\Album\\01 Song.flac", null));
    }

    @Test
    void longestMatchingTailWinsOverAnotherAlbum() throws IOException {
        track("Music/Other/01 Intro.flac");
        Path right = track("Music/Witcher/01 Intro.flac");
        TrackRelinker relinker = new TrackRelinker(List.of(dir.resolve("Music")));

        assertEquals(Optional.of(right), relinker.resolve("/home/me/Witcher/01 Intro.flac", null));
    }

    @Test
    void uniqueFileNameIsEnoughWhenFoldersDiffer() throws IOException {
        Path song = track("Music/Renamed Folder/Unique Track.flac");
        TrackRelinker relinker = new TrackRelinker(List.of(dir.resolve("Music")));

        assertEquals(Optional.of(song), relinker.resolve("C:\\Old\\Folder\\unique track.FLAC", null));
    }

    @Test
    void ambiguousFileNameAloneIsNotGuessed() throws IOException {
        track("Music/A/01 Intro.flac");
        track("Music/B/01 Intro.flac");
        TrackRelinker relinker = new TrackRelinker(List.of(dir.resolve("Music")));

        assertTrue(relinker.resolve("C:\\Old\\Elsewhere\\01 Intro.flac", null).isEmpty());
    }

    @Test
    void urlsAndUnknownFilesAreNotFound() {
        TrackRelinker relinker = new TrackRelinker(List.of(dir));

        assertTrue(relinker.resolve("https://youtu.be/x", null).isEmpty());
        assertTrue(relinker.resolve("C:\\Nope\\missing.flac", null).isEmpty());
        assertTrue(relinker.resolve("   ", null).isEmpty());
    }

    @Test
    void nestedRootsAreWalkedOnce() {
        TrackRelinker relinker = new TrackRelinker(List.of(dir.resolve("Music/Playlists"), dir.resolve("Music")));

        assertEquals(List.of(dir.resolve("Music").toAbsolutePath().normalize()), relinker.roots());
    }
}
