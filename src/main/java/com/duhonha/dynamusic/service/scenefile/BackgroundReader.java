package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.ambiance.BackgroundFitMode;
import com.duhonha.dynamusic.model.BackgroundConfig;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Locale;
import java.util.Optional;

final class BackgroundReader {

    private final ScenePaths paths;
    private final MediaTally tally;
    private final List<String> warnings;

    BackgroundReader(ScenePaths paths, MediaTally tally, List<String> warnings) {
        this.paths = paths;
        this.tally = tally;
        this.warnings = warnings;
    }

    Optional<BackgroundConfig> read(JsonObject json) {
        Optional<String> file = SceneJson.text(json, "file");
        if (file.isEmpty()) return Optional.empty();
        BackgroundConfig config = new BackgroundConfig();
        config.setPath(paths.resolve(file.get(), tally));
        SceneJson.text(json, "fit").ifPresent(fit -> config.setFitMode(fit(fit)));
        SceneJson.number(json, "startMs").filter(ms -> ms >= 0).ifPresent(ms -> config.setSegmentStartMs(Math.round(ms)));
        SceneJson.number(json, "endMs").filter(ms -> ms >= 0).ifPresent(ms -> config.setSegmentEndMs(Math.round(ms)));
        SceneJson.number(json, "speed").filter(speed -> speed > 0).ifPresent(config::setPlaybackRate);
        SceneJson.bool(json, "boomerang").ifPresent(config::setBoomerangEnabled);
        return Optional.of(config);
    }

    private String fit(String raw) {
        try {
            return BackgroundFitMode.valueOf(raw.toUpperCase(Locale.ROOT)).name();
        } catch (IllegalArgumentException e) {
            warnings.add("Unknown background fit \"" + raw + "\", using fill");
            return null;
        }
    }
}
