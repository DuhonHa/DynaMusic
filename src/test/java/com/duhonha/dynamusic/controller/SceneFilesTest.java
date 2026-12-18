package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.Scene;
import com.duhonha.dynamusic.service.scenefile.MediaTally;
import com.duhonha.dynamusic.service.scenefile.SceneImport;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneFilesTest {

    @Test
    void fileNameIsSanitizedAndGetsTheSceneExtension() {
        assertEquals("Boss_ fight.dynascene.json", SceneFiles.fileName("Boss: fight."));
        assertEquals("Scene.dynascene.json", SceneFiles.fileName("  "));
    }

    @Test
    void withExtensionKeepsSceneFilesAndAppendsOtherwise() {
        assertEquals("a.dynascene", SceneFiles.withExtension(new File("a.dynascene")).getName());
        assertEquals("a.txt.dynascene.json", SceneFiles.withExtension(new File("a.txt")).getName());
    }

    @Test
    void summaryCountsFoundAndListsMissing() {
        SceneImport.Imported imported = new SceneImport.Imported(new Scene("S"), new MediaTally(),
                new MediaTally(), List.of("Unknown preset"));
        SceneImport.Result result = new SceneImport.Result(new File("s.dynascene.json"), List.of(imported), null);
        SceneImport.Result broken = new SceneImport.Result(new File("bad.dynascene.json"), List.of(), "is not valid JSON");

        String body = SceneImportSummary.body(List.of(result, broken), List.of("S (2)"));

        assertTrue(body.contains("S (2) — 0 of 0 tracks, 0 of 0 backgrounds found"));
        assertTrue(body.contains("Note: Unknown preset"));
        assertTrue(body.contains("bad.dynascene.json — is not valid JSON"));
        assertEquals("Import 2 scenes?", SceneImportSummary.header(2));
    }
}
