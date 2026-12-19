package com.duhonha.dynamusic.controller;

import javafx.animation.PauseTransition;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.util.Duration;

final class EditorFooter extends HBox {

    private static final Duration VISIBLE_FOR = Duration.seconds(6);

    private final PauseTransition hideTimer = new PauseTransition(VISIBLE_FOR);

    EditorFooter(Runnable onUndo) {
        super(4);
        getStyleClass().add("editor-footer");
        Label saved = new Label("Saved \u00b7");
        saved.getStyleClass().add("lbl-preview-track");
        Hyperlink undo = new Hyperlink("Undo");
        undo.setOnAction(e -> {
            hideNow();
            onUndo.run();
        });
        getChildren().addAll(saved, undo);
        hideTimer.setOnFinished(e -> hideNow());
        hideNow();
    }

    void flash() {
        setVisible(true);
        hideTimer.playFromStart();
    }

    void hideNow() {
        hideTimer.stop();
        setVisible(false);
    }
}
