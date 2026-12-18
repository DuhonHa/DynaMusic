package com.duhonha.dynamusic.controller;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;

final class ThemedDialog {

    private static final String STYLESHEET = "/styles/dark-theme.css";
    private static final String OK_LABEL = "OK";
    private static final double CONTENT_WIDTH = 420;

    private ThemedDialog() {}

    static boolean confirm(Window owner, String title, String message,
                           String confirmLabel, String cancelLabel) {
        ButtonType confirm = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(cancelLabel, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = new Alert(Alert.AlertType.NONE, message, confirm, cancel);
        alert.setTitle(title);
        alert.setHeaderText(null);
        if (owner != null) alert.initOwner(owner);
        style(alert, confirm, cancel);
        copyIcons(owner, alert);
        return alert.showAndWait().filter(b -> b == confirm).isPresent();
    }

    static boolean ask(Window owner, String title, String heading, String body,
                       String confirmLabel, String cancelLabel) {
        ButtonType confirm = new ButtonType(confirmLabel, ButtonBar.ButtonData.OK_DONE);
        ButtonType cancel = new ButtonType(cancelLabel, ButtonBar.ButtonData.CANCEL_CLOSE);
        Alert alert = message(owner, title, heading, body, confirm, cancel);
        Button cancelButton = (Button) alert.getDialogPane().lookupButton(cancel);
        cancelButton.getStyleClass().add("btn-secondary");
        cancelButton.setCancelButton(true);
        return alert.showAndWait().filter(b -> b == confirm).isPresent();
    }

    static void inform(Window owner, String title, String heading, String body) {
        message(owner, title, heading, body, new ButtonType(OK_LABEL, ButtonBar.ButtonData.OK_DONE)).showAndWait();
    }

    private static Alert message(Window owner, String title, String heading, String body,
                                 ButtonType primary, ButtonType... others) {
        ButtonType[] types = new ButtonType[others.length + 1];
        types[0] = primary;
        System.arraycopy(others, 0, types, 1, others.length);
        Alert alert = new Alert(Alert.AlertType.NONE, "", types);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setGraphic(null);
        alert.setResizable(true);
        Label headingLabel = new Label(heading);
        headingLabel.setWrapText(true);
        headingLabel.getStyleClass().add("dialog-heading");
        VBox content = new VBox(10, headingLabel);
        if (body != null && !body.isBlank()) {
            Label bodyLabel = new Label(body);
            bodyLabel.setWrapText(true);
            bodyLabel.getStyleClass().add("dialog-body");
            content.getChildren().add(bodyLabel);
        }
        content.setPrefWidth(CONTENT_WIDTH);
        alert.getDialogPane().setContent(content);
        theme(alert, owner, primary);
        ((Button) alert.getDialogPane().lookupButton(primary)).setDefaultButton(true);
        return alert;
    }

    static void inform(Window owner, String title, Node content, String closeLabel) {
        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(title);
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(content);
        ButtonType close = new ButtonType(closeLabel, ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(close);
        theme(dialog, owner, close);
        dialog.showAndWait();
    }

    static void theme(Dialog<?> dialog, Window owner, ButtonType closeType) {
        var dialogPane = dialog.getDialogPane();
        var css = ThemedDialog.class.getResource(STYLESHEET);
        if (css != null) dialogPane.getStylesheets().add(css.toExternalForm());
        dialogPane.getStyleClass().add("main-container");
        Button close = (Button) dialogPane.lookupButton(closeType);
        if (close != null) close.getStyleClass().add("btn-primary");
        if (owner != null) dialog.initOwner(owner);
        copyIcons(owner, dialog);
    }

    private static void style(Alert alert, ButtonType confirm, ButtonType cancel) {
        var dialogPane = alert.getDialogPane();
        var css = ThemedDialog.class.getResource(STYLESHEET);
        if (css != null) dialogPane.getStylesheets().add(css.toExternalForm());
        dialogPane.getStyleClass().add("main-container");
        Button confirmButton = (Button) dialogPane.lookupButton(confirm);
        Button cancelButton = (Button) dialogPane.lookupButton(cancel);
        confirmButton.getStyleClass().add("btn-secondary");
        cancelButton.getStyleClass().add("btn-primary");
        confirmButton.setDefaultButton(false);
        cancelButton.setDefaultButton(true);
        cancelButton.setCancelButton(true);
    }

    private static void copyIcons(Window owner, Dialog<?> alert) {
        if (owner instanceof Stage ownerStage
                && alert.getDialogPane().getScene().getWindow() instanceof Stage dialogStage) {
            dialogStage.getIcons().setAll(ownerStage.getIcons());
        }
    }
}
