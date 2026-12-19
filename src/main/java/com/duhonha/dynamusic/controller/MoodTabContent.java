package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;
import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.io.File;
import java.util.List;

final class MoodTabContent extends VBox {

    private final AuraSlot slot;
    private final TrackType trackType;
    private final TrackDropZone trackZone;
    private final AuraLookSection look;
    private final SlotBackgroundSection background;

    MoodTabContent(AuraSlot slot, SceneHost host, SceneHost backgroundHost, Runnable onChanged) {
        this.slot = slot;
        this.trackType = slot == AuraSlot.ON_DEMAND ? null : TrackType.valueOf(slot.name());

        setSpacing(18);
        setPadding(new Insets(14));

        if (trackType != null) {
            trackZone = new TrackDropZone(trackType, host);
            getChildren().add(titled("TRACK", trackZone));
        } else {
            trackZone = null;
        }
        look = new AuraLookSection(slot, host, onChanged);
        getChildren().add(look);
        if (trackType != null) {
            background = new SlotBackgroundSection(slot, backgroundHost);
            getChildren().add(background);
        } else {
            background = null;
        }
    }

    BackgroundEditorController backgroundEditor() {
        return background == null ? null : background.editor();
    }

    void showAll(Scene scene) {
        refresh(scene);
        if (background != null) background.showAll(scene);
    }

    void refresh(Scene scene) {
        look.refresh(scene);
        refreshTrack(scene);
    }

    void refreshTrack(Scene scene) {
        if (trackZone != null) trackZone.show(scene.getAssignments().get(trackType));
    }

    void refreshBackground(Scene scene) {
        if (background != null) background.refreshBackground(scene);
    }

    boolean pasteFiles(List<File> files) {
        return trackZone != null && trackZone.accept(files);
    }

    AuraSlot slot() {
        return slot;
    }

    private static VBox titled(String title, javafx.scene.Node content) {
        Label header = new Label(title);
        header.getStyleClass().add("lbl-session-title");
        return new VBox(6, header, content);
    }
}
