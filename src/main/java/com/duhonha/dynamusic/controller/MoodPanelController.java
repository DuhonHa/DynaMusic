package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingModel;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.model.Scene;
import com.duhonha.dynamusic.service.MusicService;
import com.duhonha.dynamusic.service.TrackNames;
import javafx.css.PseudoClass;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.ContentDisplay;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.Dragboard;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Circle;
import javafx.util.Duration;

import java.io.File;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

public final class MoodPanelController {

    private static final PseudoClass DROP_TARGET = PseudoClass.getPseudoClass("drop-target");
    private static final String PLAYING_MARK = "Playing";
    private static final String PAUSED_MARK = "Paused";
    private static final String STYLE_EMPTY = "btn-phase-empty";
    private static final String STYLE_ACTIVE = "btn-phase-active";
    private static final String STYLE_PLAYING = "btn-phase-playing";

    interface Host extends MoodBackgroundMenu.Host {
        MusicService musicService();

        NowPlayingModel nowPlaying();

        void switchTrack(TrackType type);

        void assignTrack(TrackType type, File file);
    }

    @FXML private Button btnPaused;
    @FXML private Button btnNormal;
    @FXML private Button btnRaged;
    @FXML private Button btnAdvantage;

    private final Map<TrackType, Button> moodButtons = new EnumMap<>(TrackType.class);
    private final Map<TrackType, MoodCard> moodCards = new EnumMap<>(TrackType.class);
    private Host host;
    private TrackType activeMood = TrackType.NORMAL;

    private static final class MoodCard {
        final Label title = new Label();
        final Label state = new Label();
        final ProgressBar progress = new ProgressBar(0);
        final Label track = new Label();
        final Circle dot = new Circle(5);
        final Label preset = new Label();
    }

    void attach(Host host) {
        this.host = host;
        MusicService musicService = host.musicService();
        MoodBackgroundMenu backgroundMenu = new MoodBackgroundMenu(host);
        bindCard(TrackType.PAUSED, btnPaused, 1, backgroundMenu);
        bindCard(TrackType.NORMAL, btnNormal, 2, backgroundMenu);
        bindCard(TrackType.RAGED, btnRaged, 3, backgroundMenu);
        bindCard(TrackType.ADVANTAGE, btnAdvantage, 4, backgroundMenu);
        refreshCards();
        refreshButtonStates();

        host.nowPlaying().snapshotProperty().addListener((obs, oldValue, newValue) -> refreshButtonStates());
    }

    TrackType activeMood() {
        return activeMood;
    }

    void setActiveMood(TrackType type) {
        activeMood = type;
        refreshButtonStates();
    }

    void refreshCards() {
        Scene scene = host.session().getActiveScene();
        Map<TrackType, String> assignments = scene.getAssignments();
        for (TrackType type : TrackType.values()) {
            MoodCard card = moodCards.get(type);
            String path = assignments.get(type);
            card.track.getStyleClass().remove("card-track-empty");
            if (path == null || path.isEmpty()) {
                card.track.setText("Drop a track here");
                card.track.getStyleClass().add("card-track-empty");
            } else {
                File f = new File(path);
                card.track.setText(TrackNames.title(f.getName()) + (f.isFile() ? "" : " (missing)"));
            }
            AuraConfig aura = scene.getAura(AuraSlot.of(type));
            card.dot.setFill(Color.web(aura.getPrimaryColor()));
            card.preset.setText(DisplayNames.capitalize(aura.getPreset().name()));
        }
    }

    void refreshButtonStates() {
        MusicService musicService = host.musicService();
        NowPlaying current = host.nowPlaying().get();
        for (TrackType t : TrackType.values()) {
            Button b = moodButtons.get(t);
            boolean loaded = musicService.isLoaded(t);
            boolean selected = loaded && t == activeMood;
            boolean playing = current.isSounding(NowPlayingSource.MOOD) && current.sourceName().equals(t.name());
            b.getStyleClass().removeAll(STYLE_EMPTY, STYLE_ACTIVE, STYLE_PLAYING);
            if (!loaded) b.getStyleClass().add(STYLE_EMPTY);
            if (selected) b.getStyleClass().add(STYLE_ACTIVE);
            if (playing) b.getStyleClass().add(STYLE_PLAYING);
            MoodCard card = moodCards.get(t);
            boolean isActive = t == activeMood;
            card.state.setText(playing ? PLAYING_MARK : (selected && t != TrackType.PAUSED ? PAUSED_MARK : ""));
            card.progress.setVisible(isActive);
            if (!isActive) card.progress.setProgress(0);
        }
    }

    void showProgress(Duration current, Duration total) {
        if (host.musicService().getPlaybackMode() != MusicService.PlaybackMode.MOOD) return;
        if (total == null || total.lessThanOrEqualTo(Duration.ZERO)) return;
        moodCards.get(activeMood).progress.setProgress(Math.min(1, current.toMillis() / total.toMillis()));
    }

    @FXML private void onSwitchToPaused() { host.switchTrack(TrackType.PAUSED); }
    @FXML private void onSwitchToNormal() { host.switchTrack(TrackType.NORMAL); }
    @FXML private void onSwitchToRaged() { host.switchTrack(TrackType.RAGED); }
    @FXML private void onSwitchToAdvantage() { host.switchTrack(TrackType.ADVANTAGE); }

    private void bindCard(TrackType type, Button button, int number, MoodBackgroundMenu backgroundMenu) {
        MoodCard card = new MoodCard();

        button.getStyleClass().add("mood-" + type.name().toLowerCase());
        Label title = card.title;
        title.setText(number + " · " + DisplayNames.capitalize(type.name()));
        title.getStyleClass().add("card-title");
        card.state.getStyleClass().add("card-state");
        HBox titleRow = new HBox(8, title, card.state);
        titleRow.setAlignment(Pos.CENTER);
        card.progress.getStyleClass().add("mood-progress");
        card.progress.setMaxWidth(Double.MAX_VALUE);
        card.progress.setPrefHeight(4);
        card.progress.setVisible(false);
        card.track.getStyleClass().add("card-track");
        card.track.setMaxWidth(190);
        card.track.setAlignment(Pos.CENTER);
        card.preset.getStyleClass().add("card-aura");
        HBox auraRow = new HBox(5, card.dot, card.preset);
        auraRow.setAlignment(Pos.CENTER);

        VBox box = new VBox(4, titleRow, card.track, auraRow);
        box.setAlignment(Pos.CENTER);
        VBox.setVgrow(box, Priority.ALWAYS);
        VBox content = new VBox(box, card.progress);
        content.setAlignment(Pos.CENTER);
        content.prefWidthProperty().bind(button.widthProperty().subtract(24));
        button.setText(null);
        button.setGraphic(content);
        button.setContentDisplay(ContentDisplay.GRAPHIC_ONLY);
        button.setMinWidth(0);

        button.setOnDragOver(e -> {
            if (acceptsDrop(e.getDragboard())) e.acceptTransferModes(TransferMode.COPY);
            e.consume();
        });
        button.setOnDragEntered(e -> {
            if (acceptsDrop(e.getDragboard())) button.pseudoClassStateChanged(DROP_TARGET, true);
        });
        button.setOnDragExited(e -> button.pseudoClassStateChanged(DROP_TARGET, false));
        button.setOnDragDropped(e -> {
            File audio = audioFileIn(e.getDragboard());
            File image = audio == null ? MoodDropKind.firstBackground(e.getDragboard().getFiles()) : null;
            if (audio != null) host.assignTrack(type, audio);
            else if (image != null) backgroundMenu.assign(AuraSlot.of(type), image);
            e.setDropCompleted(audio != null || image != null);
            e.consume();
        });

        button.setContextMenu(backgroundMenu.forSlot(AuraSlot.of(type)));

        moodButtons.put(type, button);
        moodCards.put(type, card);
    }

    private boolean acceptsDrop(Dragboard db) {
        return MoodDropKind.of(db == null ? List.of() : db.getFiles()) != MoodDropKind.NONE;
    }

    private File audioFileIn(Dragboard db) {
        if (db == null || !db.hasFiles()) return null;
        for (File f : db.getFiles()) {
            if (MoodDropKind.isAudio(f)) return f;
        }
        return null;
    }
}
