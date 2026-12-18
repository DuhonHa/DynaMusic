package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraPreset;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundConfig;
import com.duhonha.dynamusic.model.Scene;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneImportTest {

    @TempDir Path dir;

    private SceneImport.Result read(String json) throws IOException {
        return read(json, Optional.empty());
    }

    private SceneImport.Result read(String json, Optional<Path> library) throws IOException {
        File file = Files.writeString(dir.resolve("test.dynascene.json"), json).toFile();
        return SceneImport.readAll(List.of(file), library).get(0);
    }

    private Scene only(String json) throws IOException {
        SceneImport.Result result = read(json);
        assertFalse(result.failed(), result.error());
        assertEquals(1, result.scenes().size());
        return result.scenes().get(0).scene();
    }

    @Test
    void parsesTheFullShape() throws IOException {
        Path boss = Files.createFile(dir.resolve("Boss.flac"));
        Path castle = Files.createFile(dir.resolve("castle.mp4"));
        Path sky = Files.createFile(dir.resolve("sky.jpg"));
        SceneImport.Result result = read("""
                {"format":"dynamusic-scene","version":1,"scenes":[{
                  "name":"Boss fight",
                  "background":{"file":"castle.mp4","fit":"fit","startMs":1000,"endMs":5000,"speed":1.5,"boomerang":true},
                  "moods":{
                    "raged":{"track":"Boss.flac","preset":"fire","colors":{"primary":"#ff4a1c","secondary":"#2a0800"},
                             "intensity":0.8,"reactivity":0.2,
                             "layers":{"vignette":false,"edgeGlow":false,"embers":false,"backgroundPulse":false},
                             "background":{"file":"sky.jpg","fit":"stretch"}}
                  }}]}
                """);

        Scene scene = result.scenes().get(0).scene();
        assertEquals("Boss fight", scene.getName());
        assertEquals(boss.toString(), scene.getAssignments().get(TrackType.RAGED));
        BackgroundConfig background = scene.getBackground();
        assertEquals(castle.toString(), background.getPath());
        assertEquals("FIT", background.getFitMode());
        assertEquals(1000L, background.getSegmentStartMs());
        assertEquals(5000L, background.getSegmentEndMs());
        assertEquals(1.5, background.getPlaybackRate());
        assertTrue(background.getBoomerangEnabled());
        assertEquals(sky.toString(), scene.backgroundFor(AuraSlot.RAGED).getPath());
        assertEquals("STRETCH", scene.backgroundFor(AuraSlot.RAGED).getFitMode());
        AuraConfig aura = scene.getAura(AuraSlot.RAGED);
        assertEquals(AuraPreset.FIRE, aura.getPreset());
        assertEquals("#FF4A1C", aura.getPrimaryColor());
        assertEquals("#2A0800", aura.getSecondaryColor());
        assertEquals(0.8, aura.getIntensity());
        assertEquals(0.2, aura.getReactivity());
        assertFalse(aura.isVignette());
        assertFalse(aura.isEdgeGlow());
        assertFalse(aura.isEmbers());
        assertFalse(aura.isBackgroundPulse());
        assertEquals(2, result.scenes().get(0).backgrounds().total());
        assertEquals(2, result.scenes().get(0).backgrounds().found());
        assertEquals(1, result.scenes().get(0).tracks().found());
    }

    @Test
    void acceptsASingleSceneRoot() throws IOException {
        Scene scene = only("{\"name\":\"Solo\",\"moods\":{\"normal\":{\"preset\":\"holy\"}}}");

        assertEquals("Solo", scene.getName());
    }

    @Test
    void acceptsABareArrayOfScenes() throws IOException {
        SceneImport.Result result = read("[{\"name\":\"One\"},{\"name\":\"Two\"},7]");

        assertEquals(List.of("One", "Two"),
                result.scenes().stream().map(imported -> imported.scene().getName()).toList());
    }

    @Test
    void moodKeysAreCaseInsensitiveAndOnDemandHasAliases() throws IOException {
        for (String key : List.of("onDemand", "ON_DEMAND", "ondemand", "on demand", "On-Demand")) {
            Scene scene = only("{\"name\":\"A\",\"moods\":{\"" + key + "\":{\"preset\":\"holy\"}}}");
            assertEquals(AuraPreset.HOLY, scene.getAura(AuraSlot.ON_DEMAND).getPreset(), key);
        }
        Scene scene = only("{\"name\":\"A\",\"moods\":{\"RAGED\":{\"preset\":\"shadow\"}}}");
        assertEquals(AuraPreset.SHADOW, scene.getAura(AuraSlot.RAGED).getPreset());
    }

    @Test
    void trackOnOnDemandIsIgnored() throws IOException {
        Files.createFile(dir.resolve("a.flac"));
        SceneImport.Result result = read("{\"name\":\"A\",\"moods\":{\"onDemand\":{\"track\":\"a.flac\"}}}");

        assertTrue(result.scenes().get(0).scene().getAssignments().isEmpty());
        assertEquals(0, result.scenes().get(0).tracks().total());
    }

    @Test
    void missingFieldsTakeTheSlotDefaults() throws IOException {
        Scene scene = only("{\"name\":\"Bare\",\"moods\":{\"raged\":{}}}");

        AuraConfig raged = scene.getAura(AuraSlot.RAGED);
        assertEquals(AuraPreset.FIRE, raged.getPreset());
        assertEquals(AuraPreset.FIRE.defaults().getPrimaryColor(), raged.getPrimaryColor());
        assertEquals(0.5, raged.getIntensity());
        assertTrue(raged.isEmbers());
        assertEquals(AuraPreset.SHADOW, scene.getAura(AuraSlot.PAUSED).getPreset());
        assertEquals(AuraPreset.NEUTRAL, scene.getAura(AuraSlot.ON_DEMAND).getPreset());
        assertEquals(0.3, scene.getAura(AuraSlot.ON_DEMAND).getIntensity());
        assertNull(scene.getBackground().getPath());
    }

    @Test
    void numbersAreClamped() throws IOException {
        Scene scene = only("{\"name\":\"A\",\"moods\":{\"normal\":{\"intensity\":4,\"reactivity\":-2}}}");

        assertEquals(1.0, scene.getAura(AuraSlot.NORMAL).getIntensity());
        assertEquals(0.0, scene.getAura(AuraSlot.NORMAL).getReactivity());
    }

    @Test
    void invalidColorsAreDroppedToThePresetColor() throws IOException {
        SceneImport.Result result = read("""
                {"name":"A","moods":{"raged":{"colors":{"primary":"red","secondary":"#12345"}}}}
                """);

        AuraConfig aura = result.scenes().get(0).scene().getAura(AuraSlot.RAGED);
        assertEquals(AuraPreset.FIRE.defaultPrimary(), aura.getPrimaryColor());
        assertEquals(AuraPreset.FIRE.defaultSecondary(), aura.getSecondaryColor());
        assertEquals(2, result.scenes().get(0).warnings().size());
    }

    @Test
    void unknownPresetFallsBackToTheSlotDefaultWithAWarning() throws IOException {
        SceneImport.Result result = read("{\"name\":\"A\",\"moods\":{\"paused\":{\"preset\":\"lava\"}}}");

        SceneImport.Imported imported = result.scenes().get(0);
        assertEquals(AuraPreset.SHADOW, imported.scene().getAura(AuraSlot.PAUSED).getPreset());
        assertEquals(1, imported.warnings().size());
        assertTrue(imported.warnings().get(0).contains("lava"));
    }

    @Test
    void aDifferentFormatIsRejected() throws IOException {
        SceneImport.Result result = read("{\"format\":\"other\",\"scenes\":[{\"name\":\"A\"}]}");

        assertTrue(result.failed());
        assertEquals("is not a DynaMusic scene file", result.error());
    }

    @Test
    void aNewerVersionIsRejected() throws IOException {
        SceneImport.Result result = read("{\"format\":\"dynamusic-scene\",\"version\":2,\"scenes\":[{\"name\":\"A\"}]}");

        assertTrue(result.failed());
        assertTrue(result.error().contains("newer version"));
    }

    @Test
    void brokenJsonAndEmptyFilesFail() throws IOException {
        assertEquals(SceneImport.INVALID_JSON, read("{\"name\":").error());
        assertTrue(read("{\"format\":\"dynamusic-scene\",\"scenes\":[]}").failed());
        assertTrue(read("   ").failed());
    }

    @Test
    void relativePathsResolveAgainstTheSceneFileFolder() throws IOException {
        Path folder = Files.createDirectories(dir.resolve("audio/boss"));
        Path track = Files.createFile(folder.resolve("Theme.flac"));

        Scene scene = only("{\"name\":\"A\",\"moods\":{\"raged\":{\"track\":\"audio/boss/Theme.flac\"}}}");

        assertEquals(track.toString(), scene.getAssignments().get(TrackType.RAGED));
    }

    @Test
    void fileUrisResolve() throws IOException {
        Path track = Files.createFile(dir.resolve("Uri.flac"));

        Scene scene = only("{\"name\":\"A\",\"moods\":{\"normal\":{\"track\":\"" + track.toUri() + "\"}}}");

        assertEquals(track.toString(), scene.getAssignments().get(TrackType.NORMAL));
    }

    @Test
    void movedFilesAreRelinkedByNameUnderTheLibraryRoot() throws IOException {
        Path library = Files.createDirectories(dir.resolve("lib/Album"));
        Path track = Files.createFile(library.resolve("Moved.flac"));
        Path image = Files.createFile(library.resolve("bg.png"));
        Path sceneFolder = Files.createDirectories(dir.resolve("scenes"));
        File file = Files.writeString(sceneFolder.resolve("m.dynascene.json"), """
                {"name":"A","background":{"file":"Z:\\\\old\\\\bg.png"},
                 "moods":{"normal":{"track":"Z:\\\\old\\\\Album\\\\Moved.flac"}}}
                """).toFile();

        SceneImport.Imported imported = SceneImport.readAll(List.of(file), Optional.of(dir.resolve("lib"))).get(0)
                .scenes().get(0);

        assertEquals(track.toString(), imported.scene().getAssignments().get(TrackType.NORMAL));
        assertEquals(image.toString(), imported.scene().getBackground().getPath());
        assertEquals(0, imported.tracks().missing().size());
    }

    @Test
    void missingFilesAreKeptAndListed() throws IOException {
        SceneImport.Imported imported = read("""
                {"name":"A","background":{"file":"nowhere/sky.jpg"},
                 "moods":{"raged":{"track":"nowhere/Gone.flac"},"normal":{"track":"Gone2.flac"}}}
                """).scenes().get(0);

        assertEquals(2, imported.tracks().total());
        assertEquals(0, imported.tracks().found());
        assertEquals(List.of("Gone.flac", "Gone2.flac"), imported.tracks().missing());
        assertEquals(List.of("sky.jpg"), imported.backgrounds().missing());
        assertEquals(dir.resolve("nowhere/Gone.flac").toString(),
                imported.scene().getAssignments().get(TrackType.RAGED));
    }

    @Test
    void exportThenImportKeepsEveryField() throws IOException {
        Path track = Files.createFile(dir.resolve("T.flac"));
        Path video = Files.createFile(dir.resolve("v.mp4"));
        Path image = Files.createFile(dir.resolve("i.png"));
        Scene scene = new Scene("Round trip");
        BackgroundConfig background = new BackgroundConfig();
        background.setPath(video.toString());
        background.setFitMode("CENTER");
        background.setSegmentStartMs(10L);
        background.setSegmentEndMs(900L);
        background.setPlaybackRate(0.5);
        background.setBoomerangEnabled(false);
        scene.setBackground(background);
        BackgroundConfig own = new BackgroundConfig();
        own.setPath(image.toString());
        scene.setBackground(AuraSlot.ADVANTAGE, own);
        scene.setAssignment(TrackType.PAUSED, track.toString());
        AuraConfig aura = AuraPreset.HOLY.defaults();
        aura.setPrimaryColor("#112233");
        aura.setSecondaryColor("#445566");
        aura.setIntensity(0.77);
        aura.setReactivity(0.11);
        aura.setVignette(false);
        aura.setEdgeGlow(false);
        aura.setEmbers(false);
        aura.setBackgroundPulse(false);
        scene.setAura(AuraSlot.PAUSED, aura);
        Path out = dir.resolve("out.dynascene.json");

        SceneExport.write(out, List.of(scene));
        SceneImport.Result result = SceneImport.readAll(List.of(out.toFile()), Optional.empty()).get(0);

        assertFalse(result.failed(), result.error());
        Scene back = result.scenes().get(0).scene();
        assertEquals("Round trip", back.getName());
        assertEquals(track.toString(), back.getAssignments().get(TrackType.PAUSED));
        assertEquals(1, back.getAssignments().size());
        assertTrue(background.sameLook(back.getBackground()));
        assertEquals(false, back.getBackground().getBoomerangEnabled());
        assertEquals(image.toString(), back.backgroundFor(AuraSlot.ADVANTAGE).getPath());
        assertFalse(back.hasOwnBackground(AuraSlot.RAGED));
        for (AuraSlot slot : AuraSlot.values()) {
            AuraConfig expected = scene.getAura(slot);
            AuraConfig actual = back.getAura(slot);
            assertEquals(expected.getPreset(), actual.getPreset(), slot.name());
            assertEquals(expected.getPrimaryColor(), actual.getPrimaryColor(), slot.name());
            assertEquals(expected.getSecondaryColor(), actual.getSecondaryColor(), slot.name());
            assertEquals(expected.getIntensity(), actual.getIntensity(), slot.name());
            assertEquals(expected.getReactivity(), actual.getReactivity(), slot.name());
            assertEquals(expected.isVignette(), actual.isVignette(), slot.name());
            assertEquals(expected.isEdgeGlow(), actual.isEdgeGlow(), slot.name());
            assertEquals(expected.isEmbers(), actual.isEmbers(), slot.name());
            assertEquals(expected.isBackgroundPulse(), actual.isBackgroundPulse(), slot.name());
        }
        assertTrue(Files.readString(out).contains("\"format\": \"dynamusic-scene\""));
    }
}
