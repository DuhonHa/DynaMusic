package com.marianocarrizo.dynamusic.controller;

import javafx.css.PseudoClass;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** While files are dragged over the track list, lets the user choose: play them, or add them to a playlist. */
final class DropChoiceOverlay {

    private static final PseudoClass TARGETED = PseudoClass.getPseudoClass("targeted");

    private final HBox zones = new HBox(12);
    private final Label addLabel = new Label();

    DropChoiceOverlay(StackPane area, Supplier<String> addText,
                      Consumer<List<File>> play, Consumer<List<File>> add) {
        VBox playZone = zone(new Label("▶  Play"), "Temporary queue, nothing is saved", play);
        VBox addZone = zone(addLabel, "Adds the tracks to the playlist", add);
        zones.getChildren().addAll(playZone, addZone);
        zones.getStyleClass().add("drop-choice");
        zones.setVisible(false);
        area.getChildren().add(zones);

        area.setOnDragEntered(event -> {
            if (!event.getDragboard().hasFiles()) return;
            addLabel.setText(addText.get());
            zones.setVisible(true);
        });
        area.setOnDragExited(event -> zones.setVisible(false));
    }

    private VBox zone(Label title, String hint, Consumer<List<File>> action) {
        title.getStyleClass().add("drop-zone-title");
        Label detail = new Label(hint);
        detail.getStyleClass().add("drop-zone-hint");
        VBox zone = new VBox(6, title, detail);
        zone.setAlignment(Pos.CENTER);
        zone.setMaxSize(Double.MAX_VALUE, Double.MAX_VALUE);
        HBox.setHgrow(zone, Priority.ALWAYS);
        zone.getStyleClass().add("drop-zone");
        zone.setOnDragOver(event -> {
            if (!event.getDragboard().hasFiles()) return;
            event.acceptTransferModes(TransferMode.COPY_OR_MOVE);
            event.consume();
        });
        zone.setOnDragEntered(event -> zone.pseudoClassStateChanged(TARGETED, true));
        zone.setOnDragExited(event -> zone.pseudoClassStateChanged(TARGETED, false));
        zone.setOnDragDropped(event -> drop(event, action));
        return zone;
    }

    private void drop(DragEvent event, Consumer<List<File>> action) {
        boolean hasFiles = event.getDragboard().hasFiles();
        List<File> files = hasFiles ? List.copyOf(event.getDragboard().getFiles()) : List.of();
        event.setDropCompleted(hasFiles);
        event.consume();
        zones.setVisible(false);
        if (hasFiles) javafx.application.Platform.runLater(() -> action.accept(files));
    }
}
