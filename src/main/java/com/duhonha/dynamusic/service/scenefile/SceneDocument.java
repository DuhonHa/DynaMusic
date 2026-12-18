package com.duhonha.dynamusic.service.scenefile;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

record SceneDocument(List<JsonObject> scenes, String error) {

    static final String NOT_A_SCENE_FILE = "is not a DynaMusic scene file";
    static final String NEWER_VERSION = "was made with a newer version of DynaMusic";
    static final String NO_SCENES = "has no scenes";

    static SceneDocument of(JsonElement root) {
        if (root.isJsonArray()) return fromArray(root.getAsJsonArray());
        if (!root.isJsonObject()) return failed(NOT_A_SCENE_FILE);
        JsonObject object = root.getAsJsonObject();
        Optional<String> problem = problem(object);
        if (problem.isPresent()) return failed(problem.get());
        Optional<JsonElement> list = SceneJson.find(object, "scenes");
        if (list.isPresent() && list.get().isJsonArray()) return fromArray(list.get().getAsJsonArray());
        boolean single = SceneJson.find(object, "name").isPresent() || SceneJson.find(object, "moods").isPresent();
        return single ? new SceneDocument(List.of(object), null) : failed(NO_SCENES);
    }

    private static Optional<String> problem(JsonObject root) {
        Optional<String> format = SceneJson.text(root, "format");
        if (format.isPresent() && !format.get().equalsIgnoreCase(SceneFormat.FORMAT)) {
            return Optional.of(NOT_A_SCENE_FILE);
        }
        return SceneJson.number(root, "version").filter(version -> version > SceneFormat.VERSION)
                .map(version -> NEWER_VERSION);
    }

    private static SceneDocument fromArray(JsonArray array) {
        List<JsonObject> scenes = new ArrayList<>();
        for (JsonElement element : array) {
            if (element.isJsonObject()) scenes.add(element.getAsJsonObject());
        }
        return scenes.isEmpty() ? failed(NO_SCENES) : new SceneDocument(scenes, null);
    }

    private static SceneDocument failed(String error) {
        return new SceneDocument(List.of(), error);
    }
}
