package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingModel;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.service.CoverArtLoader;
import com.duhonha.dynamusic.service.MusicService;
import javafx.beans.property.DoubleProperty;
import javafx.geometry.Rectangle2D;
import javafx.scene.Scene;
import javafx.scene.image.Image;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.HeaderBar;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;
import javafx.util.Duration;

import java.io.File;
import java.util.Objects;

final class MiniPlayer {

    private static final String PLACEHOLDER_RESOURCE = "/images/cover-placeholder.png";
    private static final String STYLESHEET = "/styles/dark-theme.css";
    private static final int COVER_PIXELS = 512;
    private static final double SCREEN_MARGIN = 24;
    private static final Color BACKGROUND = Color.web("#1e1e24");

    interface Host {
        NowPlayingModel nowPlaying();

        MusicService musicService();

        void togglePlayback();

        void playPrevious();

        void playNext();

        void seekActive(double fraction);
    }

    private final Host host;
    private final Stage main;
    private final Stage stage = new Stage(StageStyle.EXTENDED);
    private final MiniPlayerView view = new MiniPlayerView();
    private final CoverArtLoader coverArt = new CoverArtLoader(COVER_PIXELS);
    private final Image placeholder;
    private NowPlaying shown = NowPlaying.NONE;
    private File shownCoverFile;
    private boolean placed = false;

    MiniPlayer(Host host, Stage main, DoubleProperty volume, Runnable commitVolume) {
        this.host = host;
        this.main = main;
        placeholder = new Image(Objects.requireNonNull(getClass().getResource(PLACEHOLDER_RESOURCE)).toExternalForm(),
                COVER_PIXELS, COVER_PIXELS, true, true);
        view.cover.setImage(placeholder);
        wireControls(volume, commitVolume);
        stage.setScene(scene());
        stage.setTitle("DynaMusic mini player");
        stage.setAlwaysOnTop(true);
        stage.setMinWidth(MiniPlayerShape.MIN_WIDTH);
        stage.setMinHeight(MiniPlayerShape.MIN_HEIGHT);
        HeaderBar.setPrefButtonHeight(stage, 0);
        stage.setOnCloseRequest(e -> {
            e.consume();
            backToMain();
        });
        stage.heightProperty().addListener((obs, oldHeight, newHeight) ->
                view.arrange(MiniPlayerShape.of(newHeight.doubleValue())));
        view.arrange(MiniPlayerShape.SQUARE);
        host.nowPlaying().snapshotProperty().addListener((obs, oldValue, newValue) -> render(newValue));
        render(host.nowPlaying().get());
    }

    void show() {
        if (!placed) placeAtCornerOf(main);
        placed = true;
        stage.show();
        stage.toFront();
        main.setIconified(true);
        host.musicService().reportActiveProgress();
    }

    void showPlayback(Duration current, Duration total) {
        if (stage.isShowing()) view.seekBar.showPlayback(current, total);
    }

    private void wireControls(DoubleProperty volume, Runnable commitVolume) {
        view.previous.setOnAction(e -> host.playPrevious());
        view.playPause.setOnAction(e -> host.togglePlayback());
        view.next.setOnAction(e -> host.playNext());
        view.seekBar.setOnSeekToFraction(host::seekActive);
        view.back.setOnAction(e -> backToMain());
        view.reshape.setOnAction(e -> resizeTo(view.shape().other()));
        view.volume.valueProperty().bindBidirectional(volume);
        view.volume.setOnMouseReleased(e -> commitVolume.run());
        view.volume.valueChangingProperty().addListener((obs, was, is) -> {
            if (was && !is) commitVolume.run();
        });
    }

    private Scene scene() {
        MiniPlayerShape initial = MiniPlayerShape.SQUARE;
        Scene scene = new Scene(view.root, initial.width(), initial.height(), BACKGROUND);
        scene.getStylesheets().add(Objects.requireNonNull(getClass().getResource(STYLESHEET)).toExternalForm());
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            if (e.getCode() != KeyCode.SPACE) return;
            e.consume();
            host.togglePlayback();
        });
        return scene;
    }

    private void placeAtCornerOf(Stage owner) {
        Rectangle2D area = visualBoundsOf(owner);
        stage.setWidth(MiniPlayerShape.SQUARE.width());
        stage.setHeight(MiniPlayerShape.SQUARE.height());
        stage.setX(area.getMaxX() - stage.getWidth() - SCREEN_MARGIN);
        stage.setY(area.getMaxY() - stage.getHeight() - SCREEN_MARGIN);
    }

    private void resizeTo(MiniPlayerShape shape) {
        Rectangle2D area = visualBoundsOf(stage);
        double right = Math.min(stage.getX() + stage.getWidth(), area.getMaxX());
        double bottom = Math.min(stage.getY() + stage.getHeight(), area.getMaxY());
        stage.setWidth(shape.width());
        stage.setHeight(shape.height());
        stage.setX(Math.max(area.getMinX(), right - shape.width()));
        stage.setY(Math.max(area.getMinY(), bottom - shape.height()));
    }

    private static Rectangle2D visualBoundsOf(Stage window) {
        return Screen.getScreensForRectangle(window.getX(), window.getY(), window.getWidth(), window.getHeight())
                .stream().findFirst().orElse(Screen.getPrimary()).getVisualBounds();
    }

    private void backToMain() {
        stage.hide();
        main.setIconified(false);
        main.show();
        main.toFront();
        main.requestFocus();
    }

    private void render(NowPlaying current) {
        view.title.setText(current.title());
        view.artist.setText(current.detail());
        view.playPause.showPlaying(current.playing());
        view.playPause.setDisable(current.isBusy());
        TransportAvailability supported = TransportAvailability.of(current.source());
        view.previous.setDisable(!supported.previous());
        view.next.setDisable(!supported.next());
        boolean idle = current.source() == NowPlayingSource.NONE;
        view.seekBar.setSeekEnabled(!idle && !current.isBusy());
        boolean sameTrack = current.source() == shown.source() && current.title().equals(shown.title());
        if (idle || current.isBusy() || !sameTrack) view.seekBar.showNoTrack();
        showCover(current.file());
        shown = current;
    }

    private void showCover(File file) {
        if (Objects.equals(file, shownCoverFile)) return;
        shownCoverFile = file;
        view.cover.setImage(placeholder);
        coverArt.load(file, image -> view.cover.setImage(image.orElse(placeholder)));
    }
}
