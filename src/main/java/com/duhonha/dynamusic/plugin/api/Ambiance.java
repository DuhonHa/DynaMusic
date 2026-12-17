package com.duhonha.dynamusic.plugin.api;

import javafx.scene.image.Image;
import javafx.scene.layout.Pane;

import java.util.function.Consumer;

public interface Ambiance {

    Pane background();

    boolean isVisible();

    void show();

    void hide();

    int screenCount();

    void moveToScreen(int index);

    Image snapshot();

    AudioLevels audioLevels();

    void onAudioFrame(Consumer<AudioLevels> listener);
}
