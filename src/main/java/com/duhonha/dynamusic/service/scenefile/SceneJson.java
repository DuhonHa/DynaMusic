package com.duhonha.dynamusic.service.scenefile;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;

import java.util.Map;
import java.util.Optional;

final class SceneJson {

    private SceneJson() {
    }

    static Optional<JsonElement> find(JsonObject object, String key) {
        if (object.has(key)) return Optional.of(object.get(key));
        for (Map.Entry<String, JsonElement> entry : object.entrySet()) {
            if (entry.getKey().equalsIgnoreCase(key)) return Optional.of(entry.getValue());
        }
        return Optional.empty();
    }

    static Optional<String> text(JsonObject object, String key) {
        return primitive(object, key).map(JsonPrimitive::getAsString).map(String::strip)
                .filter(value -> !value.isEmpty());
    }

    static Optional<Double> number(JsonObject object, String key) {
        Optional<String> raw = primitive(object, key).map(JsonPrimitive::getAsString);
        if (raw.isEmpty()) return Optional.empty();
        try {
            double value = Double.parseDouble(raw.get().strip());
            return Double.isFinite(value) ? Optional.of(value) : Optional.empty();
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    static Optional<Boolean> bool(JsonObject object, String key) {
        return text(object, key).filter(value -> value.equalsIgnoreCase("true") || value.equalsIgnoreCase("false"))
                .map(Boolean::parseBoolean);
    }

    static Optional<JsonObject> object(JsonObject object, String key) {
        return find(object, key).filter(JsonElement::isJsonObject).map(JsonElement::getAsJsonObject);
    }

    private static Optional<JsonPrimitive> primitive(JsonObject object, String key) {
        return find(object, key).filter(JsonElement::isJsonPrimitive).map(JsonElement::getAsJsonPrimitive);
    }
}
