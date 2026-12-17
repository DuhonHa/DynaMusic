package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.service.PlaylistImport;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ImportSummaryTest {

    private static PlaylistImport.Result result(String name, int total, List<String> missing) {
        List<PlaylistItem> items = java.util.stream.IntStream.range(0, total)
                .mapToObj(i -> new PlaylistItem("t" + i + ".flac")).toList();
        return new PlaylistImport.Result(new File(name + ".m3u8"), name, items, missing, null);
    }

    @Test
    void listsFoundCountsAndMissingTitles() {
        List<PlaylistImport.Result> results = List.of(
                result("Boss", 14, List.of("A", "B")),
                new PlaylistImport.Result(new File("bad.m3u8"), "bad", List.of(), List.of(), PlaylistImport.UNREADABLE),
                result("Calm", 1, List.of()));

        String body = ImportSummary.body(results, List.of("Boss", "Calm"));

        assertEquals("""
                Boss — 12 of 14 tracks found
                    Not found: A, B
                bad.m3u8 — could not be read
                Calm — 1 of 1 track found""", body);
    }

    @Test
    void longMissingListIsShortened() {
        assertEquals("a, b, c, d, e and 2 more", ImportSummary.missingText(List.of("a", "b", "c", "d", "e", "f", "g")));
    }

    @Test
    void takenNamesGetANumber() {
        Set<String> taken = Set.of("Boss", "Boss (2)");

        assertEquals("Boss (3)", ImportSummary.freeName("Boss", taken::contains));
        assertEquals("Calm", ImportSummary.freeName(" Calm ", taken::contains));
        assertEquals("Playlist", ImportSummary.freeName("", taken::contains));
    }

    @Test
    void headerCountsPlaylists() {
        assertEquals("Import 8 playlists?", ImportSummary.header(8));
        assertEquals("Import 1 playlist?", ImportSummary.header(1));
        assertEquals("Nothing to import", ImportSummary.header(0));
    }

    @Test
    void exportFileNameIsSafeForWindows() {
        assertEquals("Boss_ round 2.m3u8", PlaylistExport.fileName("Boss: round 2. "));
        assertEquals("Playlist.m3u8", PlaylistExport.fileName("..."));
    }
}
