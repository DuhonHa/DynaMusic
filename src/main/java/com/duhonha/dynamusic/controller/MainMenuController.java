package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.plugin.PluginManager;
import javafx.fxml.FXML;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.stage.Window;

public final class MainMenuController {

    interface Host {
        void openMusicFolder();

        void openAudioSettings();

        PluginManager plugins();

        Window window();

        void shutdownApp();
    }

    @FXML private Menu pluginsMenu;

    private final SeparatorMenuItem pluginSeparator = new SeparatorMenuItem();
    private Host host;

    void attach(Host host) {
        this.host = host;
    }

    void addPluginItem(MenuItem item) {
        var items = pluginsMenu.getItems();
        if (!items.contains(pluginSeparator)) items.add(pluginSeparator);
        items.add(item);
    }

    void removePluginItem(MenuItem item) {
        var items = pluginsMenu.getItems();
        items.remove(item);
        if (items.indexOf(pluginSeparator) == items.size() - 1) items.remove(pluginSeparator);
    }

    @FXML
    private void onOpenFolder() {
        host.openMusicFolder();
    }

    @FXML
    private void onExit() {
        host.shutdownApp();
    }

    @FXML
    private void onManagePlugins() {
        PluginsWindow.show(host.window(), host.plugins());
    }

    @FXML
    private void onAudioSettings() {
        host.openAudioSettings();
    }
}
