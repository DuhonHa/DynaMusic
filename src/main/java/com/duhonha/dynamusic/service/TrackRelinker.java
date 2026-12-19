package com.duhonha.dynamusic.service;

import java.io.File;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.regex.Pattern;

public final class TrackRelinker {

    private static final Pattern SEPARATORS = Pattern.compile("[\\\\/]+");
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern URL_SCHEME = Pattern.compile("^[a-zA-Z][a-zA-Z0-9+.-]+://.*");
    private static final String FILE_SCHEME = "file:";

    private final List<Path> roots;
    private final Function<File, List<File>> collector;
    private Map<String, List<Path>> byName;
    private TrackNameMatch fuzzy;

    public TrackRelinker(List<Path> roots) {
        this(roots, AudioFileCollector::collect);
    }

    public TrackRelinker(List<Path> roots, Function<File, List<File>> collector) {
        this.collector = collector;
        this.roots = outermost(roots);
    }

    public List<Path> roots() {
        return roots;
    }

    public Optional<Path> resolve(String location, Path baseDir) {
        if (location == null || location.isBlank()) return Optional.empty();
        Optional<Path> direct = direct(location.strip(), baseDir);
        if (direct.isPresent()) return direct;
        if (isRemote(location)) return Optional.empty();
        String searchable = toPath(location.strip()).map(Path::toString).orElse(location.strip());
        return search(searchable);
    }

    public static boolean isRemote(String location) {
        return URL_SCHEME.matcher(location.strip()).matches()
                && !location.strip().regionMatches(true, 0, FILE_SCHEME, 0, FILE_SCHEME.length());
    }

    public static String absoluteLocation(String location, Path baseDir) {
        Optional<Path> path = toPath(location.strip());
        if (path.isEmpty() || baseDir == null || path.get().isAbsolute()) {
            return path.map(Path::toString).orElse(location.strip());
        }
        return baseDir.resolve(path.get()).normalize().toString();
    }

    private static Optional<Path> direct(String location, Path baseDir) {
        Optional<Path> path = toPath(location);
        if (path.isEmpty()) return Optional.empty();
        if (path.get().isAbsolute()) return existing(path.get());
        if (baseDir == null) return Optional.empty();
        try {
            return existing(baseDir.resolve(path.get()).normalize());
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    private static Optional<Path> toPath(String location) {
        try {
            if (location.regionMatches(true, 0, FILE_SCHEME, 0, FILE_SCHEME.length())) {
                return Optional.of(Path.of(URI.create(location.replace(" ", "%20"))));
            }
            if (isRemote(location)) return Optional.empty();
            return Optional.of(Path.of(location));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }

    private static Optional<Path> existing(Path path) {
        return Files.isRegularFile(path) ? Optional.of(path) : Optional.empty();
    }

    private Optional<Path> search(String location) {
        List<String> wanted = components(location);
        if (wanted.isEmpty()) return Optional.empty();
        List<Path> candidates = index().getOrDefault(wanted.get(wanted.size() - 1), List.of());
        if (candidates.isEmpty()) return fuzzySearch(location);
        int best = 0;
        List<Path> winners = new ArrayList<>();
        for (Path candidate : candidates) {
            int score = sharedTail(wanted, candidate);
            if (score > best) {
                best = score;
                winners.clear();
            }
            if (score == best) winners.add(candidate);
        }
        if (winners.isEmpty() || (best == 1 && winners.size() > 1)) return Optional.empty();
        return Optional.of(winners.get(0));
    }

    private Optional<Path> fuzzySearch(String location) {
        List<String> parts = new ArrayList<>();
        for (String part : SEPARATORS.split(location)) {
            if (!part.isEmpty() && !part.endsWith(":")) parts.add(part);
        }
        if (parts.isEmpty()) return Optional.empty();
        index();
        return fuzzy.find(parts.get(parts.size() - 1), parts.subList(0, parts.size() - 1));
    }

    private static int sharedTail(List<String> wanted, Path candidate) {
        int shared = 0;
        int names = candidate.getNameCount();
        while (shared < wanted.size() && shared < names
                && wanted.get(wanted.size() - 1 - shared)
                        .equals(key(candidate.getName(names - 1 - shared).toString()))) {
            shared++;
        }
        return shared;
    }

    private static List<String> components(String location) {
        List<String> parts = new ArrayList<>();
        for (String part : SEPARATORS.split(location)) {
            if (part.isEmpty() || part.endsWith(":")) continue;
            parts.add(key(part));
        }
        return parts;
    }

    private Map<String, List<Path>> index() {
        if (byName != null) return byName;
        Map<String, List<Path>> built = new HashMap<>();
        for (Path root : roots) {
            if (!Files.isDirectory(root)) continue;
            for (File file : collector.apply(root.toFile())) {
                Path path = file.toPath();
                built.computeIfAbsent(key(path.getFileName().toString()), k -> new ArrayList<>()).add(path);
            }
        }
        built.values().forEach(paths -> paths.sort(Comparator.comparingInt(Path::getNameCount)
                .thenComparing(Path::toString)));
        byName = built;
        fuzzy = new TrackNameMatch(built.values().stream().flatMap(List::stream).toList());
        return byName;
    }

    static String key(String name) {
        String decomposed = Normalizer.normalize(name, Normalizer.Form.NFD);
        return DIACRITICS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
    }

    private static List<Path> outermost(List<Path> candidates) {
        List<Path> normalized = candidates.stream()
                .filter(path -> path != null)
                .map(path -> path.toAbsolutePath().normalize())
                .distinct()
                .sorted(Comparator.comparingInt(Path::getNameCount))
                .toList();
        List<Path> kept = new ArrayList<>();
        for (Path path : normalized) {
            if (kept.stream().noneMatch(path::startsWith)) kept.add(path);
        }
        return List.copyOf(kept);
    }
}
