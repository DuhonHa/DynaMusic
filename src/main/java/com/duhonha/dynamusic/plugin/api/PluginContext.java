package com.duhonha.dynamusic.plugin.api;

import com.google.gson.JsonObject;
import javafx.scene.layout.Pane;
import javafx.stage.Window;

import java.util.function.Consumer;

public interface PluginContext {

    Pane overlay();

    Pane controls();

    Mood currentMood();

    void onMoodChanged(Consumer<Mood> listener);

    boolean requestMood(Mood mood, boolean startPlaying);

    default boolean requestMood(Mood mood) {
        return requestMood(mood, true);
    }

    JsonObject settings();

    void saveSettings();

    Playback playback();

    Ambiance ambiance();

    void addMenuItem(String label, Runnable action);

    Window mainWindow();
}
