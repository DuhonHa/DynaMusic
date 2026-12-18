package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.scenefile.MediaTally;
import com.duhonha.dynamusic.service.scenefile.SceneImport;

import java.util.List;

final class SceneImportSummary {

    private SceneImportSummary() {
    }

    static String header(int scenes) {
        if (scenes == 0) return "Nothing to import";
        return scenes == 1 ? "Import 1 scene?" : "Import " + scenes + " scenes?";
    }

    static String body(List<SceneImport.Result> results, List<String> names) {
        StringBuilder out = new StringBuilder();
        int named = 0;
        for (SceneImport.Result result : results) {
            if (result.failed()) {
                line(out, result.source().getName() + " — " + result.error());
                continue;
            }
            for (SceneImport.Imported imported : result.scenes()) {
                line(out, names.get(named++) + " — " + counts(imported));
                missing(out, "tracks", imported.tracks());
                missing(out, "backgrounds", imported.backgrounds());
                imported.warnings().forEach(warning -> line(out, "    Note: " + warning));
            }
        }
        return out.toString();
    }

    static String counts(SceneImport.Imported imported) {
        MediaTally tracks = imported.tracks();
        MediaTally backgrounds = imported.backgrounds();
        return tracks.found() + " of " + tracks.total() + (tracks.total() == 1 ? " track" : " tracks")
                + ", " + backgrounds.found() + " of " + backgrounds.total()
                + (backgrounds.total() == 1 ? " background" : " backgrounds") + " found";
    }

    private static void missing(StringBuilder out, String label, MediaTally tally) {
        if (!tally.missing().isEmpty()) {
            line(out, "    Missing " + label + ": " + ImportSummary.missingText(tally.missing()));
        }
    }

    private static void line(StringBuilder out, String text) {
        if (!out.isEmpty()) out.append('\n');
        out.append(text);
    }
}
