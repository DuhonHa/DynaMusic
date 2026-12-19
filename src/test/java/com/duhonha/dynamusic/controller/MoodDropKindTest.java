package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MoodDropKindTest {

    @TempDir Path dir;

    private File make(String name) throws IOException {
        return Files.createFile(dir.resolve(name)).toFile();
    }

    @Test
    void imageAndVideoAreBackgrounds() throws IOException {
        assertEquals(MoodDropKind.BACKGROUND, MoodDropKind.of(List.of(make("a.PNG"))));
        assertEquals(MoodDropKind.BACKGROUND, MoodDropKind.of(List.of(make("b.mp4"))));
    }

    @Test
    void audioWinsOverBackground() throws IOException {
        assertEquals(MoodDropKind.AUDIO, MoodDropKind.of(List.of(make("c.jpg"), make("d.flac"))));
    }

    @Test
    void otherFilesAndFoldersAreNone() throws IOException {
        File sub = Files.createDirectory(dir.resolve("x.png")).toFile();
        assertEquals(MoodDropKind.NONE, MoodDropKind.of(List.of(make("e.txt"), sub)));
        assertEquals(MoodDropKind.NONE, MoodDropKind.of(List.of()));
    }
}
