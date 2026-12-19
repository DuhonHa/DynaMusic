package com.duhonha.dynamusic.controller;

import javafx.scene.control.TreeItem;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TreeTagFeederTest {

    private static TreeItem<File> folder(String name, List<TreeItem<File>> children) {
        TreeItem<File> item = new TreeItem<>(new File(name));
        item.getChildren().addAll(children);
        return item;
    }

    private static TreeItem<File> track(String name) {
        return new TreeItem<>(new File(name));
    }

    @Test
    void requestsOnlyTracksOfOpenFolders() {
        TreeItem<File> closed = folder("closed", List.of(track("closed/b.flac")));
        TreeItem<File> root = folder("root", List.of(closed, track("root/a.flac"), track("root/cover.jpg")));
        root.setExpanded(true);
        List<List<File>> requests = new ArrayList<>();
        new TreeTagFeeder(requests::add).feed(root);
        assertEquals(List.of(List.of(new File("root/a.flac"))), requests);
    }

    @Test
    void requestsAFolderWhenItOpens() {
        TreeItem<File> closed = folder("closed", List.of(track("closed/b.flac"), track("closed/c.mp3")));
        TreeItem<File> root = folder("root", List.of(closed));
        root.setExpanded(true);
        List<List<File>> requests = new ArrayList<>();
        new TreeTagFeeder(requests::add).feed(root);
        closed.setExpanded(true);
        assertEquals(List.of(List.of(new File("closed/b.flac"), new File("closed/c.mp3"))), requests);
    }
}
