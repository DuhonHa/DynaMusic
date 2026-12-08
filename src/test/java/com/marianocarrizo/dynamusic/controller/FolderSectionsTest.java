package com.marianocarrizo.dynamusic.controller;

import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FolderSectionsTest {

    @Test
    void titlesTheFirstTrackOfEachFolder() {
        List<File> tracks = List.of(new File("m/A/1.flac"), new File("m/A/2.flac"), new File("m/B/1.flac"));

        assertEquals(List.of("A", "", "B"), FolderSections.of(tracks));
    }

    @Test
    void aSingleFolderHasNoTitles() {
        List<File> tracks = List.of(new File("m/A/1.flac"), new File("m/A/2.flac"));

        assertEquals(List.of("", ""), FolderSections.of(tracks));
    }
}