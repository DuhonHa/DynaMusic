package com.duhonha.dynamusic.controller;

import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.TextInputDialog;
import javafx.stage.Window;

import java.util.Optional;

final class NamePrompt {

    private NamePrompt() {
    }

    static Optional<String> ask(Window owner, String title, String label, String initial) {
        TextInputDialog dialog = new TextInputDialog(initial);
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.setGraphic(null);
        dialog.setContentText(label);
        ButtonType save = new ButtonType("Save", ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType("Cancel", ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().setAll(save, cancel);
        ThemedDialog.theme(dialog, owner, save);
        dialog.getDialogPane().lookupButton(cancel).getStyleClass().add("btn-secondary");
        return dialog.showAndWait().map(String::trim).filter(name -> !name.isEmpty());
    }
}
