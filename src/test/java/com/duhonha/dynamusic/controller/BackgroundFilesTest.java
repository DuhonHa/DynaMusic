package com.duhonha.dynamusic.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

class BackgroundFilesTest {

    @TempDir
    Path dir;

    @Test
    void acceptsImagesAndVideosIgnoringCase() throws IOException {
        File png = Files.createFile(dir.resolve("a.PNG")).toFile();
        File mp4 = Files.createFile(dir.resolve("b.mp4")).toFile();
        assertTrue(BackgroundFiles.isSupported(png));
        assertTrue(BackgroundFiles.isSupported(mp4));
    }

    @Test
    void rejectsOtherFilesAndMissingOnes() throws IOException {
        File txt = Files.createFile(dir.resolve("a.txt")).toFile();
        assertFalse(BackgroundFiles.isSupported(txt));
        assertFalse(BackgroundFiles.isSupported(dir.resolve("gone.png").toFile()));
        assertFalse(BackgroundFiles.isSupported(null));
    }

    @Test
    void firstSupportedSkipsUnsupportedEntries() throws IOException {
        File txt = Files.createFile(dir.resolve("a.txt")).toFile();
        File jpg = Files.createFile(dir.resolve("b.jpg")).toFile();
        assertEquals(jpg, BackgroundFiles.firstSupported(List.of(txt, jpg)));
        assertNull(BackgroundFiles.firstSupported(List.of(txt)));
        assertNull(BackgroundFiles.firstSupported(null));
    }
}
