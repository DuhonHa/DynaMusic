package com.duhonha.dynamusic.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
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

    private Optional<Path> fuzzy(String wanted, String... files) throws IOException {
        Path lib = Files.createDirectories(dir.resolve("Lib"));
        List<File> found = Arrays.stream(files).map(file -> lib.resolve(file).toFile()).toList();
        return new TrackRelinker(List.of(lib), root -> found).resolve(wanted, null);
    }

    private Optional<Path> lib(String file) {
        return Optional.of(dir.resolve("Lib").resolve(file));
    }

    @Test
    void titleOnlyMatchesNumberedFileWithAnyExtension() throws IOException {
        assertEquals(lib("Witcher/03 - Silver for Monsters.flac"),
                fuzzy("Silver for Monsters", "Witcher/03 - Silver for Monsters.flac", "Witcher/04 - Other.flac"));
        assertEquals(lib("1-5 - Boss.flac"), fuzzy("boss.mp3", "1-5 - Boss.flac", "2 - Other.flac"));
    }

    @Test
    void accentsAndPunctuationAreIgnored() throws IOException {
        assertEquals(lib("12. Canción del Mar!.flac"), fuzzy("cancion-del_mar", "12. Canción del Mar!.flac"));
    }

    @Test
    void artistAndTitleMatchesFolderOrNumberedFile() throws IOException {
        assertEquals(lib("Pink Floyd/Time.flac"),
                fuzzy("Pink Floyd - Time", "Pink Floyd/Time.flac", "Other Band/Time.flac"));
        assertEquals(lib("Album/01 - Time.flac"),
                fuzzy("Pink Floyd - Time", "Album/01 - Time.flac", "Album/02 - Money.flac"));
    }

    @Test
    void bracketedMixIsIgnored() throws IOException {
        assertEquals(lib("Theme (Platinum Mix) [FLAC].flac"),
                fuzzy("Theme", "Theme (Platinum Mix) [FLAC].flac", "Other.flac"));
        assertEquals(lib("Theme.flac"), fuzzy("Theme (Remastered)", "Theme.flac", "Other.flac"));
    }

    @Test
    void wordSubsetMatchesOnlyWhenUnique() throws IOException {
        assertEquals(lib("Dragonborn Main Theme.flac"), fuzzy("Dragonborn", "Dragonborn Main Theme.flac", "Other.flac"));
        assertTrue(fuzzy("Dragonborn", "Dragonborn Main Theme.flac", "Dragonborn Battle Theme.flac").isEmpty());
    }

    @Test
    void tiesAreNotGuessed() throws IOException {
        assertTrue(fuzzy("Intro", "A/01 Intro.flac", "B/02 Intro.mp3").isEmpty());
    }

    @Test
    void parentFoldersBreakTies() throws IOException {
        assertEquals(lib("Witcher/01 Intro.mp3"),
                fuzzy("Witcher/Intro", "Witcher/01 Intro.mp3", "Skyrim/02 Intro.mp3"));
    }

    @Test
    void exactNameIsPreferredOverFuzzy() throws IOException {
        assertEquals(lib("Boss.flac"), fuzzy("Boss.flac", "Boss.flac", "01 Boss.flac", "Boss Theme.flac"));
    }
}
