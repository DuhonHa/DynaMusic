package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.AudioFileCollector;
import javafx.scene.control.TreeItem;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

final class TreeTagFeeder {

    private final Consumer<List<File>> request;

    TreeTagFeeder(Consumer<List<File>> request) {
        this.request = request;
    }

    void feed(TreeItem<File> root) {
        visit(root);
    }

    private void visit(TreeItem<File> folder) {
        if (folder == null) return;
        folder.expandedProperty().addListener((obs, was, now) -> {
            if (now) requestTracks(folder);
        });
        if (folder.isExpanded()) requestTracks(folder);
        for (TreeItem<File> child : folder.getChildren()) {
            if (!child.getChildren().isEmpty()) visit(child);
        }
    }

    private void requestTracks(TreeItem<File> folder) {
        List<File> tracks = tracksIn(folder);
        if (!tracks.isEmpty()) request.accept(tracks);
    }

    static List<File> tracksIn(TreeItem<File> folder) {
        List<File> tracks = new ArrayList<>();
        for (TreeItem<File> child : folder.getChildren()) {
            File file = child.getValue();
            if (file != null && child.getChildren().isEmpty() && AudioFileCollector.isAudioFile(file)) tracks.add(file);
        }
        return tracks;
    }
}
