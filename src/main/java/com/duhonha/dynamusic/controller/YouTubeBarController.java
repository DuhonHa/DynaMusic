package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.ambiance.YoutubePicker;
import com.duhonha.dynamusic.component.IconButton;
import com.duhonha.dynamusic.component.Icons;
import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.service.YouTubeDownloader;
import com.duhonha.dynamusic.service.YtDlpManager;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.input.Clipboard;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.util.Optional;
import java.util.function.Supplier;

public final class YouTubeBarController {

    interface Host {
        String selectedPlaylistName();

        void showPendingPlaylistEntry(String text);

        void addPlaylistItem(String playlistName, PlaylistItem item);

        void refreshPlaylistView();

        void playNow(File file, String title);

        Optional<String> promptNewPlaylistName();

        void assignTrack(TrackType type, File file);
    }

    private static final String INVALID_URL_MESSAGE = "Not a valid YouTube URL.";

    @FXML private TextField txtYoutubeUrl;
    @FXML private Button btnPlayYoutube;
    @FXML private IconButton btnBrowseYoutube;
    @FXML private Label lblYoutubeError;

    private final YouTubeDownloader youTubeDownloader = new YouTubeDownloader();
    private final PauseTransition statusClear = new PauseTransition(Duration.seconds(5));
    private Host host;
    private Supplier<TrackType> sessionMood = () -> null;

    void attach(Host host, Supplier<TrackType> sessionMood) {
        this.host = host;
        this.sessionMood = sessionMood;
        txtYoutubeUrl.setOnAction(e -> onPlayYoutubeUrl());
        btnBrowseYoutube.setIcon(Icons.SEARCH);
        btnBrowseYoutube.setHint("Search YouTube");
        statusClear.setOnFinished(e -> hideMessage());
        YtDlpManager manager = YtDlpManager.get();
        manager.setStatusListener(msg -> Platform.runLater(() -> showStatus(msg)));
        manager.ensureReadyAsync();
    }

    boolean pasteFromClipboard() {
        Clipboard clipboard = Clipboard.getSystemClipboard();
        return clipboard.hasString() && offerLink(clipboard.getString());
    }

    boolean offerLink(String text) {
        String url = text == null ? "" : text.trim();
        if (YouTubeDownloader.extractVideoId(url).isEmpty()) return false;
        Platform.runLater(() -> choose(url));
        return true;
    }

    private void choose(String url) {
        hideMessage();
        TrackType mood = sessionMood.get();
        YoutubeChoice.ask(window(), mood).ifPresent(action -> {
            switch (action) {
                case PLAY -> playNow(url);
                case ADD -> addToPlaylist(url);
                case MOOD -> useForMood(url, mood);
            }
        });
    }

    private void addToPlaylist(String url) {
        String selected = host.selectedPlaylistName();
        Optional<String> playlistName = selected == null || selected.isBlank()
                ? host.promptNewPlaylistName() : Optional.of(selected);
        playlistName.ifPresent(name -> addToPlaylist(name, url));
    }

    private void addToPlaylist(String playlistName, String url) {
        Optional<String> videoId = YouTubeDownloader.extractVideoId(url);
        if (videoId.isEmpty()) {
            showError(INVALID_URL_MESSAGE);
            return;
        }
        host.showPendingPlaylistEntry("⬇ Downloading... (" + videoId.get() + ")");
        txtYoutubeUrl.clear();

        youTubeDownloader.downloadAsync(url, videoId.get(),
                result -> Platform.runLater(() ->
                        host.addPlaylistItem(playlistName, new PlaylistItem(result.getPath(), url, result.getTitle()))),
                err -> Platform.runLater(() -> {
                    host.refreshPlaylistView();
                    ThemedDialog.inform(window(), "Download failed", "Couldn't download the video.", String.valueOf(err));
                })
        );
    }

    private void useForMood(String url, TrackType mood) {
        Optional<String> videoId = YouTubeDownloader.extractVideoId(url);
        if (videoId.isEmpty() || mood == null) {
            showError(INVALID_URL_MESSAGE);
            return;
        }
        showStatus("Downloading track...");
        youTubeDownloader.downloadAsync(url, videoId.get(),
                result -> Platform.runLater(() -> {
                    statusClear.playFromStart();
                    host.assignTrack(mood, new File(result.getPath()));
                }),
                err -> Platform.runLater(() -> showError("Download failed: " + err))
        );
    }

    private Window window() {
        return txtYoutubeUrl.getScene() == null ? null : txtYoutubeUrl.getScene().getWindow();
    }

    @FXML
    private void onPlayYoutubeUrl() {
        hideMessage();
        playNow(txtYoutubeUrl.getText().trim());
    }

    @FXML
    private void onBrowseYouTube() {
        Stage owner = (Stage) btnBrowseYoutube.getScene().getWindow();
        YoutubePicker.show(owner, youTubeDownloader, result -> playNow(result.url()));
    }

    private void playNow(String url) {
        Optional<String> videoId = YouTubeDownloader.extractVideoId(url);
        if (videoId.isEmpty()) {
            showError(INVALID_URL_MESSAGE);
            return;
        }
        btnPlayYoutube.setDisable(true);
        showStatus("Downloading track...");
        youTubeDownloader.downloadAsync(url, videoId.get(),
                result -> Platform.runLater(() -> {
                    btnPlayYoutube.setDisable(false);
                    statusClear.playFromStart();
                    txtYoutubeUrl.clear();
                    host.playNow(new File(result.getPath()), result.displayName());
                }),
                err -> Platform.runLater(() -> {
                    btnPlayYoutube.setDisable(false);
                    showError("Download failed: " + err);
                })
        );
    }

    private void showStatus(String message) {
        boolean error = message.startsWith("Could not");
        lblYoutubeError.setText(message);
        lblYoutubeError.setStyle(error ? "" : "-fx-text-fill: #8a8f98;");
        setMessageVisible(true);
        statusClear.stop();
        if (!message.endsWith("...")) {
            statusClear.setDuration(Duration.seconds(error ? 10 : 4));
            statusClear.playFromStart();
        }
    }

    private void showError(String message) {
        statusClear.stop();
        lblYoutubeError.setStyle("");
        lblYoutubeError.setText(message);
        setMessageVisible(true);
    }

    private void hideMessage() {
        lblYoutubeError.setText("");
        setMessageVisible(false);
    }

    private void setMessageVisible(boolean visible) {
        lblYoutubeError.setVisible(visible);
        lblYoutubeError.setManaged(visible);
    }
}
