package com.duhonha.dynamusic.ambiance;

import javafx.animation.PauseTransition;
import javafx.scene.Cursor;
import javafx.scene.Scene;
import javafx.scene.input.MouseEvent;
import javafx.util.Duration;

final class CursorAutoHide {

    private static final Duration IDLE = Duration.seconds(2);

    private final Scene scene;
    private final PauseTransition idle = new PauseTransition(IDLE);

    CursorAutoHide(Scene scene) {
        this.scene = scene;
        idle.setOnFinished(e -> scene.setCursor(Cursor.NONE));
        scene.addEventHandler(MouseEvent.MOUSE_ENTERED, e -> wake());
        scene.addEventHandler(MouseEvent.MOUSE_MOVED, e -> wake());
        scene.addEventHandler(MouseEvent.MOUSE_DRAGGED, e -> wake());
        scene.addEventHandler(MouseEvent.MOUSE_PRESSED, e -> wake());
        scene.addEventHandler(MouseEvent.MOUSE_EXITED, e -> stop());
    }

    void stop() {
        idle.stop();
        scene.setCursor(Cursor.DEFAULT);
    }

    private void wake() {
        scene.setCursor(Cursor.DEFAULT);
        idle.playFromStart();
    }
}
