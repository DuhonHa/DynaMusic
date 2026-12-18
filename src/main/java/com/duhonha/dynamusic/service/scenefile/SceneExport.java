package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundConfig;
import com.duhonha.dynamusic.model.Scene;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

public final class SceneExport {

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();

    private SceneExport() {
    }

    public static void write(Path target, List<Scene> scenes) throws IOException {
        Files.writeString(target, toJson(scenes), StandardCharsets.UTF_8);
    }

    public static String toJson(List<Scene> scenes) {
        JsonObject root = new JsonObject();
        root.addProperty("format", SceneFormat.FORMAT);
        root.addProperty("version", SceneFormat.VERSION);
        JsonArray array = new JsonArray();
        scenes.forEach(scene -> array.add(scene(scene)));
        root.add("scenes", array);
        return GSON.toJson(root) + "\n";
    }

    private static JsonObject scene(Scene scene) {
        JsonObject json = new JsonObject();
        json.addProperty("name", scene.getName());
        background(scene.getBackground()).ifPresent(background -> json.add("background", background));
        JsonObject moods = new JsonObject();
        for (AuraSlot slot : AuraSlot.values()) moods.add(SceneMoods.keyOf(slot), mood(scene, slot));
        json.add("moods", moods);
        return json;
    }

    private static JsonObject mood(Scene scene, AuraSlot slot) {
        JsonObject json = new JsonObject();
        if (slot != AuraSlot.ON_DEMAND) {
            String track = scene.getAssignments().get(TrackType.valueOf(slot.name()));
            if (track != null) json.addProperty("track", track);
        }
        aura(json, scene.getAura(slot));
        if (scene.hasOwnBackground(slot)) {
            background(scene.backgroundFor(slot)).ifPresent(background -> json.add("background", background));
        }
        return json;
    }

    private static void aura(JsonObject json, AuraConfig aura) {
        json.addProperty("preset", aura.getPreset().name().toLowerCase(Locale.ROOT));
        JsonObject colors = new JsonObject();
        colors.addProperty("primary", aura.getPrimaryColor());
        colors.addProperty("secondary", aura.getSecondaryColor());
        json.add("colors", colors);
        json.addProperty("intensity", aura.getIntensity());
        json.addProperty("reactivity", aura.getReactivity());
        JsonObject layers = new JsonObject();
        layers.addProperty("vignette", aura.isVignette());
        layers.addProperty("edgeGlow", aura.isEdgeGlow());
        layers.addProperty("embers", aura.isEmbers());
        layers.addProperty("backgroundPulse", aura.isBackgroundPulse());
        json.add("layers", layers);
    }

    private static Optional<JsonObject> background(BackgroundConfig config) {
        if (config == null || config.getPath() == null || config.getPath().isBlank()) return Optional.empty();
        JsonObject json = new JsonObject();
        json.addProperty("file", config.getPath());
        if (config.getFitMode() != null) json.addProperty("fit", config.getFitMode().toLowerCase(Locale.ROOT));
        if (config.getSegmentStartMs() != null) json.addProperty("startMs", config.getSegmentStartMs());
        if (config.getSegmentEndMs() != null) json.addProperty("endMs", config.getSegmentEndMs());
        if (config.getPlaybackRate() != null) json.addProperty("speed", config.getPlaybackRate());
        if (config.getBoomerangEnabled() != null) json.addProperty("boomerang", config.getBoomerangEnabled());
        return Optional.of(json);
    }
}
