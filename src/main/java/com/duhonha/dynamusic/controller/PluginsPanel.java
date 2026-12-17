package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.plugin.PluginInfo;
import com.duhonha.dynamusic.plugin.PluginManager;
import javafx.scene.control.Label;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

final class PluginsPanel {

    static final String EMPTY = "No plugins installed. Use Plugins > Manage plugins to install one.";
    static final String OFF = "Off. Turn it on in Plugins > Manage plugins.";

    private PluginsPanel() {}

    static void attach(VBox target, PluginManager manager) {
        manager.onChange(() -> fill(target, manager));
        fill(target, manager);
    }

    private static void fill(VBox target, PluginManager manager) {
        target.getChildren().clear();
        if (manager.infos().isEmpty()) target.getChildren().add(wrapped(EMPTY, "plugins-hint"));
        for (PluginInfo info : manager.infos()) target.getChildren().add(row(manager, info));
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
