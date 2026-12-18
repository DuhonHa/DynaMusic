package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.audio.AudioFormat;
import com.duhonha.dynamusic.enums.TrackType;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.input.DragEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.FileChooser;

import java.io.File;
import java.util.List;
import java.util.Optional;

final class TrackDropZone extends VBox {

    private static final String EMPTY_TITLE = "No track";
    private static final String HINT = "Drop or paste a file to replace it";

    private final TrackType type;
    private final SceneHost host;
    private final Label title = new Label(EMPTY_TITLE);

    TrackDropZone(TrackType type, SceneHost host) {
        this.type = type;
        this.host = host;
        getStyleClass().addAll("drop-zone", "track-drop-zone");
        setSpacing(6);
        setAlignment(Pos.CENTER);

        title.getStyleClass().add("drop-zone-title");
        title.setMaxWidth(Double.MAX_VALUE);
        Label hint = new Label(HINT);
        hint.getStyleClass().add("drop-zone-hint");

        Button choose = new Button("Choose...");
        choose.getStyleClass().add("btn-secondary");
        choose.setOnAction(e -> chooseTrack());
        Button clear = new Button("Clear");
        clear.getStyleClass().add("btn-secondary");
        clear.setOnAction(e -> host.clearTrack(type));
        HBox buttons = new HBox(8, choose, clear);
        buttons.setAlignment(Pos.CENTER);
        HBox.setHgrow(choose, Priority.NEVER);

        getChildren().addAll(title, hint, buttons);
        setOnDragOver(this::onDragOver);
        setOnDragDropped(this::onDragDropped);
    }

    void show(String path) {
        title.setText(path == null ? EMPTY_TITLE : new File(path).getName());
    }

    boolean accept(List<File> files) {
        Optional<File> audio = files.stream().filter(AudioFormat::isSupported).findFirst();
        audio.ifPresent(file -> host.assignTrack(type, file));
        return audio.isPresent();
    }

    private void onDragOver(DragEvent event) {
        if (event.getDragboard().hasFiles()
                && event.getDragboard().getFiles().stream().anyMatch(AudioFormat::isSupported)) {
            event.acceptTransferModes(TransferMode.COPY);
        }
        event.consume();
    }

    private void onDragDropped(DragEvent event) {
        boolean done = event.getDragboard().hasFiles() && accept(event.getDragboard().getFiles());
        event.setDropCompleted(done);
        event.consume();
    }

    private void chooseTrack() {
        FileChooser chooser = new FileChooser();
        chooser.setTitle("Select track for " + SlotSummary.capitalize(type.name()));
        chooser.getExtensionFilters().add(
                new FileChooser.ExtensionFilter("Audio (" + AudioFormat.displayList() + ")",
                        AudioFormat.chooserPatterns()));
        String current = host.session().getActiveScene().getAssignments().get(type);
        File dir = null;
        if (current != null) dir = new File(current).getParentFile();
        if (dir == null || !dir.isDirectory()) {
            String last = host.session().getLastFolderPath();
            if (last != null) dir = new File(last);
        }
        if (dir != null && dir.isDirectory()) chooser.setInitialDirectory(dir);
        File file = chooser.showOpenDialog(getScene().getWindow());
        if (file != null) host.assignTrack(type, file);
    }
}
