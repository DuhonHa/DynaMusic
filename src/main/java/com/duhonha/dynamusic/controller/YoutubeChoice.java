package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.Locale;
import java.util.Optional;

final class YoutubeChoice {

    enum Action { PLAY, ADD, MOOD }

    private YoutubeChoice() {
    }

    static Optional<Action> ask(Window owner, TrackType mood) {
        ButtonType play = new ButtonType("Play now", ButtonBar.ButtonData.OK_DONE);
        ButtonType add = new ButtonType("Add to playlist", ButtonBar.ButtonData.OTHER);
        ButtonType useMood = new ButtonType("Use for " + moodName(mood), ButtonBar.ButtonData.OTHER);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle("YouTube link");
        dialog.setHeaderText(null);
        Label heading = new Label("What should happen with this link?");
        heading.getStyleClass().add("dialog-heading");
        dialog.getDialogPane().setContent(new VBox(heading));
        dialog.getDialogPane().getButtonTypes().add(play);
        dialog.getDialogPane().getButtonTypes().add(add);
        if (mood != null) dialog.getDialogPane().getButtonTypes().add(useMood);
        dialog.getDialogPane().getButtonTypes().add(cancel);
        ThemedDialog.theme(dialog, owner, play);
        styleSecondary(dialog, add);
        if (mood != null) styleSecondary(dialog, useMood);
        styleSecondary(dialog, cancel);
        ButtonType picked = dialog.showAndWait().orElse(cancel);
        if (picked == play) return Optional.of(Action.PLAY);
        if (picked == add) return Optional.of(Action.ADD);
        if (picked == useMood) return Optional.of(Action.MOOD);
        return Optional.empty();
    }

    static String moodName(TrackType mood) {
        if (mood == null) return "";
        String lower = mood.name().toLowerCase(Locale.ROOT);
        return Character.toUpperCase(lower.charAt(0)) + lower.substring(1);
    }

    private static void styleSecondary(Dialog<ButtonType> dialog, ButtonType type) {
        Button button = (Button) dialog.getDialogPane().lookupButton(type);
        button.getStyleClass().add("btn-secondary");
    }
}
