package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.plugin.PluginInfo;
import com.duhonha.dynamusic.plugin.PluginManager;
import javafx.application.Platform;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.util.List;

final class PluginsPanel {

    static final String EMPTY = "No plugins installed yet. Drop a plugin .jar here.";
    static final String INSTALL = "Install a plugin…";
    static final String OFF = "Off. Turn it on in Plugins > Manage plugins.";

    private PluginsPanel() {}

    static void attach(VBox target, PluginManager manager) {
        manager.onChange(() -> fill(target, manager));
        fill(target, manager);
        acceptDrops(target, manager);
    }

    private static void fill(VBox target, PluginManager manager) {
        target.getChildren().clear();
        if (manager.infos().isEmpty()) {
            target.getChildren().addAll(wrapped(EMPTY, "plugins-hint"), installButton(target, manager));
        }
        for (PluginInfo info : manager.infos()) target.getChildren().add(row(manager, info));
    }

    private static Button installButton(VBox target, PluginManager manager) {
        Button button = new Button(INSTALL);
        button.getStyleClass().add("btn-secondary");
        button.setOnAction(e -> PluginsWindow.show(target.getScene().getWindow(), manager));
        return button;
    }

    private static void acceptDrops(VBox target, PluginManager manager) {
        target.parentProperty().addListener((obs, was, parent) -> watchDrops(target, manager, scrollOf(parent)));
        watchDrops(target, manager, scrollOf(target.getParent()));
    }

    private static void watchDrops(VBox target, PluginManager manager, ScrollPane scroll) {
        if (scroll == null) return;
        target.minHeightProperty().bind(scroll.heightProperty().subtract(2));
        scroll.setOnDragOver(PluginsPanel::accept);
        scroll.setOnDragDropped(event -> {
            List<File> files = event.getDragboard().getFiles();
            boolean jars = PluginsWindow.hasJars(files);
            event.setDropCompleted(jars);
            event.consume();
            if (jars) Platform.runLater(() -> PluginsWindow.installDropped(scroll.getScene().getWindow(), manager, files));
        });
    }

    private static void accept(DragEvent event) {
        if (event.getDragboard().hasFiles() && PluginsWindow.hasJars(event.getDragboard().getFiles())) {
            event.acceptTransferModes(TransferMode.COPY);
        }
        event.consume();
    }

    private static ScrollPane scrollOf(Node node) {
        Node current = node;
        while (current != null && !(current instanceof ScrollPane)) current = current.getParent();
        return (ScrollPane) current;
    }

    private static VBox row(PluginManager manager, PluginInfo info) {
        Label name = new Label(info.name());
        name.getStyleClass().add("plugins-name");
        VBox row = new VBox(8, name);
        row.getStyleClass().add("plugins-row");
        Pane controls = manager.controls(info.id());
        if (!manager.isEnabled(info.id())) row.getChildren().add(wrapped(OFF, "plugins-hint"));
        else if (controls != null) row.getChildren().add(controls);
        return row;
    }

    private static Label wrapped(String text, String styleClass) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add(styleClass);
        return label;
    }
}
