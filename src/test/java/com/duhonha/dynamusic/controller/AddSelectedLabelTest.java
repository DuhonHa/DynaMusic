package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AddSelectedLabelTest {

    @TempDir
    Path dir;

    @Test
    void folderSelected() {
        assertEquals("Add 1 folder", AddSelectedLabel.of(Optional.of(dir.toFile())));
    }

    @Test
    void trackSelected() throws IOException {
        File file = Files.createFile(dir.resolve("a.flac")).toFile();
        assertEquals("Add 1 track", AddSelectedLabel.of(Optional.of(file)));
    }

    @Test
    void nothingOrMissingSelected() {
        assertEquals("Add selected", AddSelectedLabel.of(Optional.empty()));
        assertEquals("Add selected", AddSelectedLabel.of(Optional.of(dir.resolve("gone").toFile())));
    }
}
