package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

final class SceneReader {

    private final ScenePaths paths;
    private final List<String> warnings = new ArrayList<>();
    private final MediaTally tracks = new MediaTally();
    private final MediaTally backgrounds = new MediaTally();
    private final BackgroundReader backgroundReader;
    private final AuraReader auraReader = new AuraReader(warnings);

    SceneReader(ScenePaths paths) {
        this.paths = paths;
        this.backgroundReader = new BackgroundReader(paths, backgrounds, warnings);
    }

    SceneImport.Imported read(JsonObject json, String fallbackName) {
        Scene scene = new Scene(SceneJson.text(json, "name").orElse(fallbackName));
        SceneJson.object(json, "background").flatMap(backgroundReader::read).ifPresent(scene::setBackground);
        SceneJson.object(json, "moods").ifPresent(moods -> readMoods(scene, moods));
        scene.ensureAuras();
        return new SceneImport.Imported(scene, tracks, backgrounds, List.copyOf(warnings));
    }

    private void readMoods(Scene scene, JsonObject moods) {
        for (Map.Entry<String, JsonElement> entry : moods.entrySet()) {
            var slot = SceneMoods.slotOf(entry.getKey());
            if (slot.isEmpty()) {
                warnings.add("Ignored unknown mood \"" + entry.getKey() + "\"");
            } else if (entry.getValue().isJsonObject()) {
                readMood(scene, slot.get(), entry.getValue().getAsJsonObject());
            }
        }
    }

    private void readMood(Scene scene, AuraSlot slot, JsonObject mood) {
        if (slot != AuraSlot.ON_DEMAND) {
            SceneJson.text(mood, "track").ifPresent(track ->
                    scene.setAssignment(TrackType.valueOf(slot.name()), paths.resolve(track, tracks)));
        }
        scene.setAura(slot, auraReader.read(slot, mood));
        SceneJson.object(mood, "background").flatMap(backgroundReader::read)
                .ifPresent(background -> scene.setBackground(slot, background));
    }
}
