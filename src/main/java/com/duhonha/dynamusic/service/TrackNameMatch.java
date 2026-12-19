package com.duhonha.dynamusic.service;

import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Pattern;

final class TrackNameMatch {

    private static final int FOLDER_DEPTH = 3;
    private static final Pattern EXTENSION = Pattern.compile(
            "\\.(flac|mp3|wav|ogg|oga|opus|m4a|aac|wma|aiff|aif|ape|alac|wv|mp4|webm|mka)$",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern TRACK_NUMBER = Pattern.compile(
            "^\\d{1,3}(?:-\\d{1,3})?(?:\\s*[-.)]\\s*|\\s+)(?=\\S)");
    private static final Pattern BRACKETS = Pattern.compile("\\([^)]*\\)|\\[[^\\]]*\\]");
    private static final Pattern NON_ALPHANUMERIC = Pattern.compile("[^\\p{L}\\p{N}]+");
    private static final Pattern DIACRITICS = Pattern.compile("\\p{M}+");
    private static final Pattern ARTIST_SPLIT = Pattern.compile("\\s+[-\u2013\u2014]\\s+");
    private static final Pattern DIGITS = Pattern.compile("\\d+");

    private record Entry(Path path, Set<String> words, Set<String> folderWords) {
    }

    private record Wanted(String strict, String loose, Set<String> words) {
    }

    private final Map<String, List<Entry>> strictIndex = new HashMap<>();
    private final Map<String, List<Entry>> looseIndex = new HashMap<>();
    private final List<Entry> entries = new ArrayList<>();

    TrackNameMatch(Collection<Path> paths) {
        for (Path path : paths) {
            Wanted name = parse(path.getFileName().toString());
            Set<String> folders = new HashSet<>();
            Path parent = path.getParent();
            for (int depth = 0; depth < FOLDER_DEPTH && parent != null && parent.getFileName() != null; depth++) {
                folders.addAll(words(parent.getFileName().toString()));
                parent = parent.getParent();
            }
            Entry entry = new Entry(path, name.words(), folders);
            entries.add(entry);
            strictIndex.computeIfAbsent(name.strict(), k -> new ArrayList<>()).add(entry);
            looseIndex.computeIfAbsent(name.loose(), k -> new ArrayList<>()).add(entry);
        }
    }

    Optional<Path> find(String fileName, List<String> parentNames) {
        String base = EXTENSION.matcher(fileName).replaceFirst("");
        Wanted full = parse(fileName);
        if (full.loose().isEmpty()) return Optional.empty();
        Set<String> hint = new HashSet<>();
        parentNames.forEach(parent -> hint.addAll(words(parent)));
        Set<String> artist = Set.of();
        Wanted title = null;
        String[] split = ARTIST_SPLIT.split(base, 2);
        if (split.length == 2) {
            Set<String> artistWords = words(split[0]);
            Wanted candidate = parse(split[1]);
            if (!artistWords.isEmpty() && !isNumber(artistWords) && !candidate.loose().isEmpty()) {
                artist = artistWords;
                title = candidate;
                hint.addAll(artistWords);
            }
        }
        List<Entry> found = byKey(strictIndex, full.strict(), title == null ? null : title.strict(), artist);
        if (found.isEmpty()) found = byKey(looseIndex, full.loose(), title == null ? null : title.loose(), artist);
        if (found.isEmpty()) found = subset(full.words(), Set.of());
        if (found.isEmpty() && title != null) found = subset(title.words(), artist);
        return pick(found, hint);
    }

    private static List<Entry> byKey(Map<String, List<Entry>> index, String full, String title, Set<String> artist) {
        List<Entry> exact = index.getOrDefault(full, List.of());
        if (!exact.isEmpty() || title == null) return exact;
        List<Entry> titled = index.getOrDefault(title, List.of());
        List<Entry> filtered = titled.stream().filter(entry -> mentions(entry, artist)).toList();
        return filtered.isEmpty() ? titled : filtered;
    }

    private List<Entry> subset(Set<String> wanted, Set<String> artist) {
        if (wanted.isEmpty()) return List.of();
        int bestDiff = Integer.MAX_VALUE;
        List<Entry> best = new ArrayList<>();
        for (Entry entry : entries) {
            if (entry.words().isEmpty() || !related(wanted, entry.words()) || !mentions(entry, artist)) continue;
            int diff = Math.abs(wanted.size() - entry.words().size());
            if (diff < bestDiff) {
                bestDiff = diff;
                best.clear();
            }
            if (diff == bestDiff) best.add(entry);
        }
        return best;
    }

    private static boolean related(Set<String> wanted, Set<String> candidate) {
        return candidate.containsAll(wanted) || (candidate.size() >= 2 && wanted.containsAll(candidate));
    }

    private static boolean mentions(Entry entry, Set<String> artist) {
        return entry.folderWords().containsAll(artist) || entry.words().containsAll(artist);
    }

    private static Optional<Path> pick(List<Entry> found, Set<String> hint) {
        if (found.isEmpty()) return Optional.empty();
        if (found.size() == 1) return Optional.of(found.get(0).path());
        int best = 0;
        Entry winner = null;
        boolean tied = false;
        for (Entry entry : found) {
            int score = (int) entry.folderWords().stream().filter(hint::contains).count();
            if (score > best) {
                best = score;
                winner = entry;
                tied = false;
            } else if (score == best) {
                tied = true;
            }
        }
        return winner == null || tied ? Optional.empty() : Optional.of(winner.path());
    }

    private static boolean isNumber(Set<String> words) {
        return words.stream().allMatch(word -> DIGITS.matcher(word).matches());
    }

    private static Wanted parse(String fileName) {
        String base = EXTENSION.matcher(fileName).replaceFirst("");
        String strict = clean(base);
        String loose = clean(BRACKETS.matcher(base).replaceAll(" "));
        if (loose.isEmpty()) loose = strict;
        return new Wanted(strict, loose, words(loose));
    }

    private static String clean(String text) {
        String stripped = TRACK_NUMBER.matcher(text.strip()).replaceFirst("");
        return normalize(stripped);
    }

    private static Set<String> words(String text) {
        String normalized = normalize(text);
        if (normalized.isEmpty()) return Set.of();
        return new HashSet<>(List.of(normalized.split(" ")));
    }

    private static String normalize(String text) {
        String decomposed = Normalizer.normalize(text, Normalizer.Form.NFD);
        String plain = DIACRITICS.matcher(decomposed).replaceAll("").toLowerCase(Locale.ROOT);
        return NON_ALPHANUMERIC.matcher(plain).replaceAll(" ").strip();
    }
}
