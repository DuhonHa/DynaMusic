package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.NowPlayingInfo;
import javafx.scene.control.MenuItem;
import javafx.stage.Window;

public interface PluginServices {

    PluginServices NONE = new PluginServices() { };

    default NowPlayingInfo nowPlaying() {
        return NowPlayingInfo.NONE;
    }

    default void togglePlay() {
    }

    default void next() {
    }

    default void previous() {
    }

    default void seek(double fraction) {
    }

    default double volume() {
        return 0;
    }

    default void setVolume(double volume) {
    }

    default Window mainWindow() {
        return null;
    }

    default void addMenuItem(MenuItem item) {
    }

    default void removeMenuItem(MenuItem item) {
    }
}
