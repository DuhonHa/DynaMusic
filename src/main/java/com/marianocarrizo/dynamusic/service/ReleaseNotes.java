package com.marianocarrizo.dynamusic.service;

import com.marianocarrizo.dynamusic.config.SessionConfig;
import com.marianocarrizo.dynamusic.service.UpdateChecker.Version;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * The "what's new" notes bundled with the app, one section per version:
 * a "## 2.2.0" heading followed by "- change" lines.
 */
public final class ReleaseNotes {

    public static final String RESOURCE = "/whats-new.md";

    public record Release(Version version, List<String> changes) {}

    private ReleaseNotes() {}

    public static List<Release> parse(String text) {
        List<Release> releases = new ArrayList<>();
        Version version = null;
        List<String> changes = new ArrayList<>();
        for (String raw : text.split("\\R")) {
            String line = raw.strip();
            if (line.startsWith("## ")) {
                if (version != null) releases.add(new Release(version, List.copyOf(changes)));
                version = Version.parse(line.substring(3)).orElse(null);
                changes.clear();
            } else if (line.startsWith("- ") && version != null) {
                changes.add(line.substring(2).strip());
            }
        }
        if (version != null) releases.add(new Release(version, List.copyOf(changes)));
        return releases;
    }

    public static List<Release> bundled() {
        try (InputStream in = ReleaseNotes.class.getResourceAsStream(RESOURCE)) {
            if (in == null) return List.of();
            return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
        } catch (IOException e) {
            return List.of();
        }
    }

    /**
     * The notes to show on start, newest first: every version after the last one the user saw, up to the running one.
     * Nothing on a fresh install or a build without a version; only the running version's notes when the user
     * comes from a version that did not record what it had seen.
     */
    public static List<Release> toShow(List<Release> all, Optional<Version> running, String lastSeen) {
        if (running.isEmpty() || SessionConfig.FRESH_INSTALL.equals(lastSeen)) return List.of();
        Version current = running.get();
        Optional<Version> seen = Version.parse(lastSeen);
        return all.stream()
                .filter(r -> !r.version().isNewerThan(current))
                .filter(r -> seen.map(s -> r.version().isNewerThan(s)).orElse(r.version().equals(current)))
                .filter(r -> !r.changes().isEmpty())
                .sorted(Comparator.comparing(Release::version).reversed())
                .toList();
    }
}
