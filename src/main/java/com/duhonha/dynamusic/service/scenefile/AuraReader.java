package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraPreset;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.regex.Pattern;

final class AuraReader {

    private static final Pattern HEX = Pattern.compile("#?[0-9A-Fa-f]{6}");

    private final List<String> warnings;

    AuraReader(List<String> warnings) {
        this.warnings = warnings;
    }

    AuraConfig read(AuraSlot slot, JsonObject mood) {
        AuraConfig aura = preset(slot, mood).defaults();
        SceneJson.object(mood, "colors").ifPresent(colors -> {
            color(colors, "primary", aura::setPrimaryColor);
            color(colors, "secondary", aura::setSecondaryColor);
        });
        SceneJson.number(mood, "intensity").ifPresent(aura::setIntensity);
        SceneJson.number(mood, "reactivity").ifPresent(aura::setReactivity);
        SceneJson.object(mood, "layers").ifPresent(layers -> {
            SceneJson.bool(layers, "vignette").ifPresent(aura::setVignette);
            SceneJson.bool(layers, "edgeGlow").ifPresent(aura::setEdgeGlow);
            SceneJson.bool(layers, "embers").ifPresent(aura::setEmbers);
            SceneJson.bool(layers, "backgroundPulse").ifPresent(aura::setBackgroundPulse);
        });
        return aura;
    }

    private AuraPreset preset(AuraSlot slot, JsonObject mood) {
        AuraPreset fallback = Scene.defaultPreset(slot);
        Optional<String> named = SceneJson.text(mood, "preset");
        if (named.isEmpty()) return fallback;
        try {
            return AuraPreset.valueOf(named.get().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            warnings.add("Unknown preset \"" + named.get() + "\" for " + SceneMoods.keyOf(slot) + ", using "
                    + fallback.name().toLowerCase(Locale.ROOT));
            return fallback;
        }
    }

    private void color(JsonObject colors, String key, Consumer<String> setter) {
        Optional<String> value = SceneJson.text(colors, key);
        if (value.isEmpty()) return;
        if (!HEX.matcher(value.get()).matches()) {
            warnings.add("Ignored invalid color \"" + value.get() + "\"");
            return;
        }
        String hex = value.get().startsWith("#") ? value.get() : "#" + value.get();
        setter.accept(hex.toUpperCase(Locale.ROOT));
    }
}
