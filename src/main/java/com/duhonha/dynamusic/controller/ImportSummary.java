package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.PlaylistImport;

import java.util.List;
import java.util.function.Predicate;

final class ImportSummary {

    private static final int MISSING_SHOWN = 5;
    private static final String FALLBACK_NAME = "Playlist";

    private ImportSummary() {
    }

    static String header(int playlists) {
        if (playlists == 0) return "Nothing to import";
        return playlists == 1 ? "Import 1 playlist?" : "Import " + playlists + " playlists?";
    }

    static String body(List<PlaylistImport.Result> results, List<String> names) {
        StringBuilder out = new StringBuilder();
        int named = 0;
        for (PlaylistImport.Result result : results) {
            if (!out.isEmpty()) out.append('\n');
            if (result.failed()) {
                out.append(result.source().getName()).append(" — ").append(result.error());
                continue;
            }
            out.append(names.get(named++)).append(" — ").append(foundText(result.found(), result.total()));
            if (!result.missing().isEmpty()) out.append('\n').append("    Not found: ").append(missingText(result.missing()));
        }
        return out.toString();
    }

    static String foundText(int found, int total) {
        return found + " of " + total + (total == 1 ? " track found" : " tracks found");
    }

    static String missingText(List<String> missing) {
        String shown = String.join(", ", missing.subList(0, Math.min(MISSING_SHOWN, missing.size())));
        int rest = missing.size() - MISSING_SHOWN;
        return rest > 0 ? shown + " and " + rest + " more" : shown;
    }

    static String freeName(String preferred, Predicate<String> taken) {
        String base = preferred == null || preferred.isBlank() ? FALLBACK_NAME : preferred.strip();
        String candidate = base;
        for (int n = 2; taken.test(candidate); n++) candidate = base + " (" + n + ")";
        return candidate;
    }
}
