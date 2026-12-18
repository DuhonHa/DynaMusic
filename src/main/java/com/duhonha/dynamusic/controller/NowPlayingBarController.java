package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.audio.AudioQuality;
import com.duhonha.dynamusic.audio.stream.OutputStatus;
import com.duhonha.dynamusic.component.CoverView;
import com.duhonha.dynamusic.component.IconButton;
import com.duhonha.dynamusic.component.IconToggleButton;
import com.duhonha.dynamusic.component.Icons;
import com.duhonha.dynamusic.component.PlayPauseButton;
import com.duhonha.dynamusic.component.SeekBar;
import com.duhonha.dynamusic.model.LoadState;
import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.model.RepeatMode;
import com.duhonha.dynamusic.service.AppVersion;
import com.duhonha.dynamusic.service.CoverArtLoader;
import javafx.scene.Cursor;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressIndicator;
import javafx.scene.control.Tooltip;
import javafx.scene.image.Image;
import javafx.scene.input.ContextMenuEvent;
import javafx.scene.input.MouseButton;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.File;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BiConsumer;

public final class NowPlayingBarController {

    private static final String PLACEHOLDER_RESOURCE = "/images/cover-placeholder.png";
    private static final int PLACEHOLDER_PIXELS = 112;
    private static final String FAILED_DETAIL_STYLE = "now-playing-failed";
    private static final String HI_RES_STYLE = "now-playing-quality-hires";
    private static final String BIT_PERFECT_STYLE = "now-playing-output-bitperfect";
    private static final String COMPACT_STYLE = "compact";
    private static final String OUTPUT_TIP =
            "Shared: Windows mixes this app with others. Exclusive: bit-perfect, other apps are muted.";

    interface Host extends VolumeController.Host, TrackActionsMenu.Host, MiniPlayer.Host {
        boolean isShuffleOn();

        void setShuffle(boolean on);

        RepeatMode repeatMode(NowPlayingSource source);

        RepeatMode cycleRepeat(NowPlayingSource source);

        default void revealPlayingTrack() {
        }
    }

    @FXML private HBox trackInfo;
    @FXML private Region moodStrip;
    @FXML private CoverView cover;
    @FXML private Label lblTitle;
    @FXML private ProgressIndicator loadingIndicator;
    @FXML private Label lblDetail;
    @FXML private Label lblSource;
    @FXML private Label lblQuality;
    @FXML private Label lblOutput;
    @FXML private IconToggleButton btnShuffle;
    @FXML private IconButton btnPrevious;
    @FXML private PlayPauseButton btnPlayPause;
    @FXML private IconButton btnNext;
    @FXML private IconToggleButton btnRepeat;
    @FXML private SeekBar seekBar;
    @FXML private VolumeController volumeController;
    @FXML private Label lblVersion;
    @FXML private IconButton btnMiniPlayer;

    private final CoverArtLoader coverArt = new CoverArtLoader();
    private Image placeholder;
    private Host host;
    private TrackActionsMenu trackMenu;
    private NowPlaying shown = NowPlaying.NONE;
    private BiConsumer<Duration, Duration> progress = (current, total) -> { };
    private File shownCoverFile;
    private MiniPlayer miniPlayer;
    private boolean compact = false;

    @FXML
    public void initialize() {
        placeholder = new Image(Objects.requireNonNull(getClass().getResource(PLACEHOLDER_RESOURCE)).toExternalForm(),
                PLACEHOLDER_PIXELS, PLACEHOLDER_PIXELS, true, true);
        cover.setImage(placeholder);
        lblVersion.setText(AppVersion.label());
        btnShuffle.setIcon(Icons.SHUFFLE);
        btnShuffle.setHint("Shuffle");
        btnPrevious.setIcon(Icons.PREVIOUS);
        btnPrevious.setHint("Previous track");
        btnNext.setIcon(Icons.NEXT);
        btnNext.setHint("Next track");
        btnMiniPlayer.setIcon(Icons.MINI_PLAYER);
        btnMiniPlayer.setHint("Mini player");
        lblOutput.setTooltip(new Tooltip(OUTPUT_TIP));
        lblTitle.setOnMouseClicked(e -> {
            if (e.getButton() == MouseButton.PRIMARY && host.nowPlaying().get().source() == NowPlayingSource.PLAYLIST) {
                host.revealPlayingTrack();
            }
        });
        showRepeat(RepeatMode.OFF);
    }

    void attach(Host host, BiConsumer<Duration, Duration> progress) {
        this.host = host;
        this.progress = progress;
        trackMenu = new TrackActionsMenu(host);
        trackInfo.setOnContextMenuRequested(this::showTrackMenu);
        seekBar.setOnSeekToFraction(host::seekActive);
        host.musicService().setActiveProgressListener(this::showPlayback);
        volumeController.attach(host);
        host.nowPlaying().snapshotProperty().addListener((obs, oldValue, newValue) -> render(newValue));
        host.musicService().quality().onLoaded(() -> showQuality(shown.file()));
        host.musicService().setOnOutputChanged(this::showOutput);
        render(host.nowPlaying().get());
    }

    private void showTrackMenu(ContextMenuEvent event) {
        File playing = host.nowPlaying().get().file();
        if (playing == null) return;
        trackMenu.show(trackInfo, playing, event.getScreenX(), event.getScreenY());
        event.consume();
    }

    void restoreVolume(double volume) {
        volumeController.restore(volume);
    }

    void refresh() {
        render(host.nowPlaying().get());
    }

    void setCompact(boolean on) {
        compact = on;
        trackInfo.getParent().getStyleClass().remove(COMPACT_STYLE);
        if (on) trackInfo.getParent().getStyleClass().add(COMPACT_STYLE);
        showQuality(shown.file());
        showOutput();
    }

    private void showPlayback(Duration current, Duration total) {
        seekBar.showPlayback(current, total);
        if (miniPlayer != null) miniPlayer.showPlayback(current, total);
        progress.accept(current, total);
    }

    @FXML
    private void onMiniPlayer() {
        if (miniPlayer == null) {
            miniPlayer = new MiniPlayer(host, (Stage) btnMiniPlayer.getScene().getWindow(),
                    volumeController.level(), volumeController::commit);
        }
        miniPlayer.show();
    }

    @FXML
    private void onTogglePlayPause() {
        host.togglePlayback();
    }

    @FXML
    private void onPrevious() {
        host.playPrevious();
    }

    @FXML
    private void onNext() {
        host.playNext();
    }

    @FXML
    private void onShuffle() {
        host.setShuffle(btnShuffle.isSelected());
    }

    @FXML
    private void onRepeat() {
        showRepeat(host.cycleRepeat(host.nowPlaying().get().source()));
    }

    private void showRepeat(RepeatMode mode) {
        btnRepeat.setIcon(mode == RepeatMode.ONE ? Icons.REPEAT_ONE : Icons.REPEAT);
        btnRepeat.setHint(mode.hint());
        btnRepeat.setSelected(mode.isActive());
    }

    private void render(NowPlaying current) {
        Optional<MoodNowPlaying> mood = MoodNowPlaying.of(current, host.session().getActiveScene().getName());
        lblTitle.setText(mood.map(MoodNowPlaying::title).orElse(current.title()));
        lblTitle.setCursor(current.source() == NowPlayingSource.PLAYLIST ? Cursor.HAND : Cursor.DEFAULT);
        showText(lblDetail, mood.map(MoodNowPlaying::detail).orElse(current.detail()));
        showMoodStrip(mood.map(MoodNowPlaying::styleClass).orElse(""));
        showText(lblSource, current.badge());
        btnPlayPause.showPlaying(current.playing());
        btnPlayPause.setDisable(current.isBusy());
        loadingIndicator.setVisible(current.isLoading());
        loadingIndicator.setManaged(current.isLoading());
        lblDetail.getStyleClass().remove(FAILED_DETAIL_STYLE);
        if (current.state() == LoadState.FAILED) lblDetail.getStyleClass().add(FAILED_DETAIL_STYLE);
        TransportAvailability supported = TransportAvailability.of(current.source());
        btnShuffle.setDisable(!supported.shuffle());
        btnPrevious.setDisable(!supported.previous());
        btnNext.setDisable(!supported.next());
        btnRepeat.setDisable(!supported.repeat());
        btnShuffle.setSelected(supported.shuffle() && host.isShuffleOn());
        showRepeat(supported.repeat() ? host.repeatMode(current.source()) : RepeatMode.OFF);
        boolean idle = current.source() == NowPlayingSource.NONE;
        seekBar.setSeekEnabled(!idle && !current.isBusy());
        showProgress(current, idle);
        showCover(current.file());
        showQuality(current.file());
        showOutput();
        shown = current;
    }

    private void showMoodStrip(String styleClass) {
        moodStrip.getStyleClass().removeIf(style -> style.startsWith(MoodNowPlaying.STYLE_PREFIX));
        boolean show = !styleClass.isEmpty();
        if (show) moodStrip.getStyleClass().add(styleClass);
        moodStrip.setVisible(show);
        moodStrip.setManaged(show);
    }

    private void showQuality(File file) {
        Optional<AudioQuality> quality = file == null ? Optional.empty() : host.musicService().quality().peek(file);
        showText(lblQuality, hidesStreamInfo() ? "" : quality.map(AudioQuality::label).orElse(""));
        lblQuality.getStyleClass().remove(HI_RES_STYLE);
        if (quality.map(AudioQuality::isHiRes).orElse(false)) lblQuality.getStyleClass().add(HI_RES_STYLE);
    }

    private void showOutput() {
        OutputStatus output = host.musicService().activeOutput();
        showText(lblOutput, hidesStreamInfo() ? "" : output.label());
        lblOutput.getStyleClass().remove(BIT_PERFECT_STYLE);
        if (output.bitPerfect()) lblOutput.getStyleClass().add(BIT_PERFECT_STYLE);
    }

    private boolean hidesStreamInfo() {
        return compact || host.nowPlaying().get().source() == NowPlayingSource.MOOD;
    }

    private void showText(Label label, String text) {
        label.setText(text);
        label.setVisible(!text.isEmpty());
        label.setManaged(!text.isEmpty());
    }

    private void showProgress(NowPlaying current, boolean idle) {
        boolean sameTrack = current.source() == shown.source() && current.title().equals(shown.title());
        if (idle || current.isBusy() || !sameTrack) seekBar.showNoTrack();
        if (!idle && !current.isBusy()) host.musicService().reportActiveProgress();
    }

    private void showCover(File file) {
        if (Objects.equals(file, shownCoverFile)) return;
        shownCoverFile = file;
        coverArt.load(file, image -> cover.setImage(image.orElse(placeholder)));
    }
}
