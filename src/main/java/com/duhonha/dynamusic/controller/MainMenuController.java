package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.plugin.PluginManager;
import javafx.beans.property.BooleanProperty;
import javafx.fxml.FXML;
import javafx.scene.control.CheckMenuItem;
import javafx.scene.control.Menu;
import javafx.scene.control.MenuItem;
import javafx.scene.control.SeparatorMenuItem;
import javafx.stage.Window;

public final class MainMenuController {

    interface Host {
        void openMusicFolder();

        void importPlaylists();

        void exportPlaylist();

        void importScenes();

        void exportScene();

        void openAudioSettings();

        PluginManager plugins();

        Window window();

        void shutdownApp();

        SessionConfig session();

        void saveSession();

        void openSupportPage();
    }

    @FXML private Menu pluginsMenu;
    @FXML private CheckMenuItem minimizeToTray;
    @FXML private Menu helpMenu;
    @FXML private MenuItem updateItem;
    @FXML private SeparatorMenuItem updateSeparator;

    private final SeparatorMenuItem pluginSeparator = new SeparatorMenuItem();
    private Host host;

    void attach(Host host) {
        this.host = host;
    }

    BooleanProperty minimizeToTray() {
        return minimizeToTray.selectedProperty();
    }

    void showMinimizeToTray() {
        minimizeToTray.setSelected(host.session().isMinimizeToTray());
    }

    void showUpdateHint(String version, Runnable reveal) {
        boolean show = version != null;
        helpMenu.setText(show ? "Help \u2022" : "Help");
        helpMenu.getStyleClass().remove("has-update");
        if (show) helpMenu.getStyleClass().add("has-update");
        updateItem.setText(show ? "Update " + version + " is ready\u2026" : "");
        updateItem.setOnAction(e -> reveal.run());
        updateItem.setVisible(show);
        updateSeparator.setVisible(show);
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
    private void onImportPlaylists() {
        host.importPlaylists();
    }

    @FXML
    private void onExportPlaylist() {
        host.exportPlaylist();
    }

    @FXML
    private void onImportScenes() {
        host.importScenes();
    }

    @FXML
    private void onExportScene() {
        host.exportScene();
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
    private void onMinimizeToTray() {
        host.session().setMinimizeToTray(minimizeToTray.isSelected());
        host.saveSession();
    }

    @FXML
    private void onAudioSettings() {
        host.openAudioSettings();
    }

    @FXML
    private void onShortcuts() {
        ShortcutsDialog.show(host.window());
    }

    @FXML
    private void onWhatsNew() {
        WhatsNewDialog.showCurrent(host.window());
    }

    @FXML
    private void onSupport() {
        host.openSupportPage();
    }
}
