package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.model.PlaylistItem;

import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class PlaylistImport {

    public record Result(File source, String suggestedName, List<PlaylistItem> items, List<String> missing,
                         String error) {

        public int total() {
            return items.size();
        }

        public int found() {
            return items.size() - missing.size();
        }

        public boolean failed() {
            return error != null;
        }
    }

    public static final String UNREADABLE = "could not be read";
    public static final String EMPTY = "has no tracks";

    private PlaylistImport() {
    }

    public static List<Result> readAll(List<File> playlistFiles, Optional<Path> libraryRoot) {
        TrackRelinker relinker = new TrackRelinker(searchRoots(playlistFiles, libraryRoot));
        List<Result> results = new ArrayList<>();
        for (File file : playlistFiles) results.add(read(file, relinker));
        return results;
    }

    static List<Path> searchRoots(List<File> playlistFiles, Optional<Path> libraryRoot) {
        List<Path> roots = new ArrayList<>();
        libraryRoot.ifPresent(roots::add);
        for (File file : playlistFiles) {
            Path folder = file.getAbsoluteFile().toPath().getParent();
            if (folder != null && folder.getParent() != null) roots.add(folder);
        }
        return roots;
    }

    static Result read(File file, TrackRelinker relinker) {
        String name = M3uPlaylist.nameOf(file);
        List<M3uPlaylist.Entry> entries;
        try {
            entries = M3uPlaylist.read(file.toPath());
        } catch (IOException e) {
            return new Result(file, name, List.of(), List.of(), UNREADABLE);
        }
        if (entries.isEmpty()) return new Result(file, name, List.of(), List.of(), EMPTY);
        Path baseDir = file.getAbsoluteFile().toPath().getParent();
        List<PlaylistItem> items = new ArrayList<>();
        List<String> missing = new ArrayList<>();
        for (M3uPlaylist.Entry entry : entries) {
            Optional<Path> resolved = relinker.resolve(entry.location(), baseDir);
            if (resolved.isEmpty() && entry.youtubeUrl() == null && entry.title() != null) {
                resolved = relinker.resolve(entry.title(), null);
            }
            if (resolved.isPresent()) {
                String title = entry.youtubeUrl() != null ? entry.title() : null;
                items.add(new PlaylistItem(resolved.get().toString(), entry.youtubeUrl(), title));
            } else {
                String location = TrackRelinker.absoluteLocation(entry.location(), baseDir);
                String title = entry.title() != null ? entry.title() : M3uPlaylist.nameOf(new File(location));
                items.add(new PlaylistItem(location, entry.youtubeUrl(), title));
                missing.add(title);
            }
        }
        return new Result(file, name, items, missing, null);
    }
}
