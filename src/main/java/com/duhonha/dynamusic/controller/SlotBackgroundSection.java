package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundTarget;
import com.duhonha.dynamusic.model.Scene;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.io.UncheckedIOException;

final class SlotBackgroundSection extends VBox {

    private static final String EDITOR_TITLE = "BACKGROUND";

    private final AuraSlot slot;
    private final SceneHost host;
    private final BackgroundEditorController editor;
    private final RadioButton same = new RadioButton("Same as scene");
    private final RadioButton own = new RadioButton("Own background");
    private final Parent editorRoot;

    SlotBackgroundSection(AuraSlot slot, SceneHost host) {
        this.slot = slot;
        this.host = host;
        setSpacing(8);

        Label header = new Label(EDITOR_TITLE);
        header.getStyleClass().add("lbl-session-title");
        ToggleGroup group = new ToggleGroup();
        same.setToggleGroup(group);
        own.setToggleGroup(group);
        same.setOnAction(e -> useScene());
        own.setOnAction(e -> showEditor(true));

        try {
            FXMLLoader loader = new FXMLLoader(
                    SlotBackgroundSection.class.getResource("/views/background_editor.fxml"));
            editorRoot = loader.load();
            editor = loader.getController();
        } catch (IOException e) {
            throw new UncheckedIOException("Could not load background editor", e);
        }
        stripTitle(editorRoot);
        editor.init(host, BackgroundTarget.of(slot));
        getChildren().addAll(header, same, own, editorRoot);
        showEditor(false);
    }

    BackgroundEditorController editor() {
        return editor;
    }

    void showAll(Scene scene) {
        editor.refresh();
        syncRadios(scene);
    }

    void refreshBackground(Scene scene) {
        editor.refreshLabel();
        syncRadios(scene);
    }

    static void stripTitle(Parent root) {
        if (root instanceof Pane pane) {
            pane.getChildren().removeIf(n -> n instanceof Label l && EDITOR_TITLE.equals(l.getText()));
        }
    }

    private void syncRadios(Scene scene) {
        boolean hasOwn = scene.hasOwnBackground(slot);
        (hasOwn ? own : same).setSelected(true);
        showEditor(hasOwn);
    }

    private void showEditor(boolean visible) {
        editorRoot.setVisible(visible);
        editorRoot.setManaged(visible);
    }

    private void useScene() {
        showEditor(false);
        editor.discardChanges();
        Scene scene = host.session().getActiveScene();
        if (!scene.hasOwnBackground(slot)) return;
        scene.clearBackground(slot);
        host.saveSession();
        host.applyBackground();
        editor.refreshLabel();
    }
}
