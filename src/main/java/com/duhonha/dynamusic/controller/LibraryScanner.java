package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.AudioFileCollector;
import javafx.scene.control.TreeItem;

import java.io.File;
import java.nio.file.Files;
import java.util.Arrays;
import java.util.Comparator;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

final class LibraryScanner {

    static final int MAX_DEPTH = 12;

    private final LibraryFilter filter;
    private final BooleanSupplier cancelled;
    private final Function<File, String> titles;
    private final VisitedFolders visited = new VisitedFolders();

    LibraryScanner(LibraryFilter filter, BooleanSupplier cancelled) {
        this(filter, cancelled, file -> "");
    }

    LibraryScanner(LibraryFilter filter, BooleanSupplier cancelled, Function<File, String> titles) {
        this.filter = filter;
        this.cancelled = cancelled;
        this.titles = titles;
    }

    TreeItem<File> scan(File rootFolder) {
        TreeItem<File> root = new TreeItem<>(rootFolder);
        root.setExpanded(true);
        visited.firstVisit(rootFolder);
        populate(root, rootFolder, 0, filter);
        return root;
    }

    private void populate(TreeItem<File> parent, File folder, int depth, LibraryFilter active) {
        if (cancelled.getAsBoolean()) return;
        File[] entries = folder.listFiles();
        if (entries == null) return;
        Arrays.sort(entries, Comparator.comparing(File::isFile).thenComparing(f -> f.getName().toLowerCase()));
        for (File entry : entries) {
            if (entry.isDirectory()) {
                addFolder(parent, entry, depth + 1, active);
            } else if (AudioFileCollector.isAudioFile(entry) && matches(active, entry)) {
                parent.getChildren().add(new TreeItem<>(entry));
            }
        }
    }

    private boolean matches(LibraryFilter active, File file) {
        return active.matches(file.getName()) || (!active.isEmpty() && active.matches(titles.apply(file)));
    }

    private void addFolder(TreeItem<File> parent, File folder, int depth, LibraryFilter active) {
        if (depth > MAX_DEPTH || Files.isSymbolicLink(folder.toPath()) || !visited.firstVisit(folder)) return;
        boolean folderMatched = !active.isEmpty() && active.matches(folder.getName());
        TreeItem<File> item = new TreeItem<>(folder);
        populate(item, folder, depth, folderMatched ? LibraryFilter.NONE : active);
        if (item.getChildren().isEmpty()) return;
        item.setExpanded(!active.isEmpty() && !folderMatched);
        parent.getChildren().add(item);
    }
}
