package com.duhonha.dynamusic.ambiance;

import javafx.scene.input.KeyCode;

import java.util.EnumSet;
import java.util.Set;
import java.util.function.IntConsumer;

final class AmbianceKeys {

    private final Set<KeyCode> held = EnumSet.noneOf(KeyCode.class);
    private IntConsumer onMood = number -> { };
    private Runnable onTogglePlayback = () -> { };
    private Runnable onToggleFullscreen = () -> { };
    private Runnable onExitFullscreen = () -> { };

    void setOnMood(IntConsumer handler) {
        onMood = handler;
    }

    void setOnTogglePlayback(Runnable handler) {
        onTogglePlayback = handler;
    }

    void setOnToggleFullscreen(Runnable handler) {
        onToggleFullscreen = handler;
    }

    void setOnExitFullscreen(Runnable handler) {
        onExitFullscreen = handler;
    }

    static int moodNumber(KeyCode code) {
        return switch (code) {
            case DIGIT1, NUMPAD1 -> 1;
            case DIGIT2, NUMPAD2 -> 2;
            case DIGIT3, NUMPAD3 -> 3;
            case DIGIT4, NUMPAD4 -> 4;
            default -> 0;
        };
    }

    boolean pressed(KeyCode code) {
        if (!handles(code)) return false;
        if (!held.add(code)) return true;
        dispatch(code);
        return true;
    }

    void released(KeyCode code) {
        held.remove(code);
    }

    void reset() {
        held.clear();
    }

    private static boolean handles(KeyCode code) {
        return moodNumber(code) > 0
                || code == KeyCode.SPACE || code == KeyCode.F11 || code == KeyCode.ESCAPE;
    }

    private void dispatch(KeyCode code) {
        int mood = moodNumber(code);
        if (mood > 0) {
            onMood.accept(mood);
            return;
        }
        switch (code) {
            case SPACE -> onTogglePlayback.run();
            case F11 -> onToggleFullscreen.run();
            case ESCAPE -> onExitFullscreen.run();
            default -> { }
        }
    }
}
