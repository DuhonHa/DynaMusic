package com.marianocarrizo.dynamusic.controller;

import com.marianocarrizo.dynamusic.audio.AudioFormat;
import com.marianocarrizo.dynamusic.model.NowPlaying;
import com.marianocarrizo.dynamusic.model.NowPlayingModel;
import com.marianocarrizo.dynamusic.config.SessionConfig;
import com.marianocarrizo.dynamusic.model.NowPlayingSource;
import com.marianocarrizo.dynamusic.model.PlaylistItem;
import com.marianocarrizo.dynamusic.service.AudioFileCollector;
import com.marianocarrizo.dynamusic.service.FfmpegLocator;
import com.marianocarrizo.dynamusic.service.MusicService;
import com.marianocarrizo.dynamusic.service.PlaylistManager;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.StackPane;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.function.Supplier;

public final class PlaylistPanelController {

    interface Host extends FileTrackMenuItems.Host {
        SessionConfig session();

        void saveSession();

        PlaylistManager playlistManager();

        MusicService musicService();

        NowPlayingModel nowPlaying();

        Optional<File> selectedLibraryItem();

        void playPlaylistTrack(File file);

        void persistPlaylists();

        void playContext(String label, List<File> tracks, int start);
    }


    private static final String SELECT_PROMPT = "Select playlist";
    private static final String EMPTY_LIST_HINT = "Drag tracks or folders here";
    private static final String DEFAULT_PLAYLIST_NAME = "New playlist";
    private static final String NAME_REJECTED_MESSAGE = "Name already exists or is blank.";

    @FXML private ComboBox<String> cmbPlaylist;
    @FXML private ListView<PlaylistRow> lstPlaylistTracks;
    @FXML private Label lblTrackCounter;
    @FXML private Button btnSaveQueue;
    @FXML private StackPane trackArea;

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "playlist-io");
        t.setDaemon(true);
        return t;
    });
    private Host host;
    private PlaylistManager playlistManager;
    private boolean refreshing = false;
    private final DragActivity dragActivity = new DragActivity();
    private File followedTrack;

    void attach(Host host) {
        this.host = host;
        this.playlistManager = host.playlistManager();
        PlaylistTrackCell.Host trackHost = trackHost();
        cmbPlaylist.setOnAction(e -> {
            String name = cmbPlaylist.getValue();
            if (name == null || refreshing) return;
            activatePlaylist(name);
            host.saveSession();
            refresh();
        });
        host.nowPlaying().snapshotProperty().addListener((obs, oldValue, newValue) -> refreshPlayingState());
        host.musicService().tags().onLoaded(this::refreshRowLabels);
        FfmpegLocator.onResolved(() -> Platform.runLater(lstPlaylistTracks::refresh));
        lstPlaylistTracks.setPlaceholder(emptyListHint());
        lstPlaylistTracks.setOnDragEntered(e -> dragActivity.begin());
        lstPlaylistTracks.setOnDragExited(e -> dragActivity.end());
        lstPlaylistTracks.setCellFactory(lv -> new PlaylistTrackCell(trackHost, host));
        PlaylistTrackCell.acceptFileDropsOnList(lstPlaylistTracks, trackHost);
        new DropChoiceOverlay(trackArea, this::addZoneText, this::playFolders, this::addDroppedToPlaylist);
        lstPlaylistTracks.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.DELETE) onRemoveTrack();
        });
        lstPlaylistTracks.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                int idx = lstPlaylistTracks.getSelectionModel().getSelectedIndex();
                if (idx >= 0) {
                    playlistManager.startAt(idx).ifPresent(f -> {
                        host.playPlaylistTrack(f);
                        refresh();
                    });
                }
            }
        });
    }

    private static Label emptyListHint() {
        Label hint = new Label(EMPTY_LIST_HINT);
        hint.getStyleClass().add("empty-state-hint");
        return hint;
    }

    String selectedPlaylistName() {
        return cmbPlaylist.getValue();
    }

    void selectPlaylist(String name) {
        cmbPlaylist.setValue(name);
    }

    void showPendingEntry(String text) {
        lstPlaylistTracks.getItems().add(PlaylistRow.pending(text));
    }

    private List<PlaylistRow> activeRows() {
        List<PlaylistItem> items = playlistManager.getActiveItems();
        List<String> sections = playlistManager.isTransientActive()
                ? FolderSections.of(items.stream().map(item -> new File(item.getPath())).toList())
                : List.of();
        List<PlaylistRow> rows = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            PlaylistItem item = items.get(i);
            PlaylistRow row = PlaylistRow.of(item, host.musicService().tags().peek(new File(item.getPath())));
            rows.add(sections.isEmpty() ? row : row.inSection(sections.get(i)));
        }
        return rows;
    }

    private void requestTags() {
        host.musicService().tags().request(playlistManager.getActiveItems().stream()
                .map(item -> new File(item.getPath()))
                .toList());
    }

    private void refreshRowLabels() {
        List<PlaylistRow> rows = activeRows();
        for (int i = 0; i < rows.size() && i < lstPlaylistTracks.getItems().size(); i++) {
            PlaylistRow row = rows.get(i);
            if (!row.equals(lstPlaylistTracks.getItems().get(i))) lstPlaylistTracks.getItems().set(i, row);
        }
    }

    private void refreshPlayingState() {
        lstPlaylistTracks.refresh();
        lblTrackCounter.setText(playlistManager.positionLabel());
        File previous = followedTrack;
        File playing = playingPlaylistTrack();
        followedTrack = playing;
        Platform.runLater(() -> followPlayingRow(previous, playing));
    }

    private File playingPlaylistTrack() {
        NowPlaying current = host.nowPlaying().get();
        return current.source() == NowPlayingSource.PLAYLIST ? current.file() : null;
    }

    private void followPlayingRow(File previous, File playing) {
        if (dragActivity.isActive()) return;
        int index = playlistManager.currentDisplayIndex();
        RowRange visible = VisibleRows.of(lstPlaylistTracks);
        if (!PlayingRowScroll.shouldScroll(previous, playing, index, visible)) return;
        lstPlaylistTracks.scrollTo(PlayingRowScroll.topIndexFor(index, visible));
    }

    void addItem(String playlistName, PlaylistItem item) {
        playlistManager.addItem(playlistName, item);
        persist();
        refresh();
    }

    void refresh() {
        if (refreshing) return;
        refreshing = true;
        try {
            String current = playlistManager.isTransientActive() ? null : cmbPlaylist.getValue();
            cmbPlaylist.getItems().setAll(
                playlistManager.getPlaylists().stream()
                    .map(p -> p.getName())
                    .toList()
            );
            String active = playlistManager.getActivePlaylistName();
            cmbPlaylist.setPromptText(playlistManager.isTransientActive() ? active : SELECT_PROMPT);
            if (active != null && !playlistManager.isTransientActive() && cmbPlaylist.getItems().contains(active))
                cmbPlaylist.setValue(active);
            else if (current != null && cmbPlaylist.getItems().contains(current))
                cmbPlaylist.setValue(current);
            else if (playlistManager.isTransientActive())
                cmbPlaylist.setValue(null);

            int selected = lstPlaylistTracks.getSelectionModel().getSelectedIndex();
            lstPlaylistTracks.getItems().setAll(activeRows());
            btnSaveQueue.setVisible(playlistManager.isTransientActive());
            btnSaveQueue.setManaged(playlistManager.isTransientActive());
            requestTags();
            selectTrackRow(selected);
            lstPlaylistTracks.refresh();

            lblTrackCounter.setText(playlistManager.positionLabel());
        } finally {
            refreshing = false;
        }
    }

    Optional<String> promptNewName() {
        Optional<String> created = NamePrompt.ask("New Playlist", "Name:", "").flatMap(name -> {
            if (playlistManager.createPlaylist(name) == null) {
                new Alert(Alert.AlertType.WARNING, NAME_REJECTED_MESSAGE).showAndWait();
                return Optional.empty();
            }
            return Optional.of(name);
        });
        if (created.isPresent()) {
            activatePlaylist(created.get());
            refresh();
            persist();
        }
        return created;
    }

    void addLibraryItem(String playlistName, File source) {
        if (source == null) return;
        boolean isFolder = source.isDirectory();
        collectInBackground(() -> AudioFileCollector.collect(source), tracks -> {
            if (tracks.isEmpty()) {
                if (isFolder) showNoAudioFilesMessage();
                return;
            }
            addTracks(playlistName, tracks, Integer.MAX_VALUE, false);
        });
    }

    void createFromFolder(File folder) {
        if (folder == null || !folder.isDirectory()) return;
        collectInBackground(() -> AudioFileCollector.collect(folder), tracks -> {
            if (tracks.isEmpty()) {
                showNoAudioFilesMessage();
                return;
            }
            String name = playlistManager.ensurePlaylist(playlistNameFor(folder)).getName();
            addTracks(name, tracks, Integer.MAX_VALUE, true);
        });
    }

    void playFolders(List<File> items) {
        if (items.isEmpty()) return;
        File first = items.get(0);
        File named = first.isDirectory() ? first : first.getAbsoluteFile().getParentFile();
        collectInBackground(() -> AudioFileCollector.collectAll(items), tracks -> {
            if (tracks.isEmpty()) {
                showNoAudioFilesMessage();
                return;
            }
            host.playContext(playlistNameFor(named), tracks, 0);
        });
    }

    @FXML
    private void onSaveQueue() {
        String label = playlistManager.getActivePlaylistName();
        String preferred = label == null || label.isBlank() ? DEFAULT_PLAYLIST_NAME : label;
        playlistManager.saveTransient(preferred).ifPresent(name -> {
            host.session().setActivePlaylistName(name);
            persist();
            refresh();
        });
    }

    @FXML
    private void onNewPlaylist() {
        promptNewName();
    }

    @FXML
    private void onRenamePlaylist() {
        String current = cmbPlaylist.getValue();
        if (current == null) return;
        NamePrompt.ask("Rename", "New name:", current).ifPresent(name -> {
            if (!playlistManager.renamePlaylist(current, name)) {
                new Alert(Alert.AlertType.WARNING, NAME_REJECTED_MESSAGE).showAndWait();
                return;
            }
            refresh();
            persist();
        });
    }

    @FXML
    private void onDeletePlaylist() {
        String name = cmbPlaylist.getValue();
        if (name == null) return;
        boolean isEmpty = playlistManager.getPlaylists().stream()
            .filter(p -> p.getName().equals(name))
            .findFirst()
            .map(p -> p.getPaths().isEmpty())
            .orElse(true);
        if (!isEmpty) {
            Alert confirm = new Alert(Alert.AlertType.CONFIRMATION,
                "Delete playlist \"" + name + "\" and all its tracks?");
            if (confirm.showAndWait().filter(b -> b == ButtonType.OK).isEmpty()) return;
        }
        playlistManager.deletePlaylist(name);
        refresh();
        persist();
    }

    @FXML
    private void onAddToPlaylist() {
        String name = cmbPlaylist.getValue();
        if (name == null) return;
        host.selectedLibraryItem().ifPresent(file -> addLibraryItem(name, file));
    }

    @FXML
    private void onRemoveTrack() {
        removeTrackAt(lstPlaylistTracks.getSelectionModel().getSelectedIndex());
    }

    private PlaylistTrackCell.Host trackHost() {
        return new PlaylistTrackCell.Host() {
            @Override public RowPlayback playbackOf(int index) {
                NowPlaying current = host.nowPlaying().get();
                boolean currentRow = current.source() == NowPlayingSource.PLAYLIST
                        && index == playlistManager.currentDisplayIndex();
                return RowPlayback.of(currentRow, current.playing(), current.isLoading());
            }
            @Override public File trackAt(int index) {
                List<PlaylistItem> items = playlistManager.getActiveItems();
                return index >= 0 && index < items.size() ? new File(items.get(index).getPath()) : null;
            }
            @Override public String playlistName() {
                return playlistManager.getActivePlaylistName();
            }
            @Override public void filesDropped(List<File> files, int slot) {
                addDroppedToPlaylist(files);
            }
            @Override public void trackMoved(int from, int slot) {
                moveTrackToSlot(from, slot);
            }
            @Override public void removeRequested(int index) {
                removeTrackAt(index);
            }
            @Override public void rowDragStarted() {
                dragActivity.begin();
            }
            @Override public void rowDragFinished() {
                dragActivity.end();
            }
        };
    }

    private String savedTarget() {
        return playlistManager.isTransientActive() ? null : playlistManager.getActivePlaylistName();
    }

    private String addZoneText() {
        String target = savedTarget();
        return target == null ? "+  New playlist…" : "+  Add to \"" + target + "\"";
    }

    /** Adds to the selected saved playlist; with none selected, asks for a new one. Never creates one silently. */
    private void addDroppedToPlaylist(List<File> dropped) {
        String target = savedTarget();
        if (target == null) target = promptNewName().orElse(null);
        if (target == null) return;
        String name = target;
        collectInBackground(() -> AudioFileCollector.collectAll(dropped), tracks -> {
            if (tracks.isEmpty()) {
                showNoAudioFilesMessage();
                return;
            }
            addTracks(name, tracks, Integer.MAX_VALUE, false);
        });
    }

    private void collectInBackground(Supplier<List<File>> collector, Consumer<List<File>> onCollected) {
        CompletableFuture.supplyAsync(collector, ioExecutor).whenComplete((tracks, error) ->
                Platform.runLater(() -> onCollected.accept(error == null ? tracks : List.of())));
    }

    private void showNoAudioFilesMessage() {
        new Alert(Alert.AlertType.INFORMATION, "No audio files (" + AudioFormat.displayList() + ") found in that folder.").showAndWait();
    }

    private static String playlistNameFor(File folder) {
        String name = folder.getName();
        if (name.isEmpty()) name = folder.getPath().replaceAll("[\\\\/]+$", "");
        return name.isEmpty() ? DEFAULT_PLAYLIST_NAME : name;
    }

    private void addTracks(String playlistName, List<File> tracks, int slot, boolean activate) {
        String activeBefore = playlistManager.isTransientActive() ? null : playlistManager.getActivePlaylistName();
        boolean isActive = playlistName.equalsIgnoreCase(activeBefore);
        int selected = lstPlaylistTracks.getSelectionModel().getSelectedIndex();
        int added = playlistManager.insertTracks(playlistName, tracks, slot);
        if (activate || activeBefore == null) {
            activatePlaylist(playlistName);
            if (!isActive) selected = -1;
        }
        if (isActive && slot <= selected) selected += added;
        refresh();
        selectTrackRow(selected);
        persist();
    }

    private void selectTrackRow(int index) {
        if (index < 0 || index >= lstPlaylistTracks.getItems().size()) return;
        lstPlaylistTracks.getSelectionModel().select(index);
    }

    private void activatePlaylist(String name) {
        playlistManager.setActivePlaylist(name);
        host.session().setActivePlaylistName(name);
    }

    private void moveTrackToSlot(int from, int slot) {
        if (playlistManager.getActivePlaylistName() == null) return;
        int to = slot > from ? slot - 1 : slot;
        if (to == from) return;
        playlistManager.reorderActive(from, to);
        refresh();
        lstPlaylistTracks.getSelectionModel().select(to);
        persistUnlessTransient();
    }

    private void removeTrackAt(int index) {
        if (playlistManager.getActivePlaylistName() == null || index < 0) return;
        playlistManager.removeActive(index);
        refresh();
        selectTrackRow(Math.min(index, lstPlaylistTracks.getItems().size() - 1));
        persistUnlessTransient();
    }

    private void persistUnlessTransient() {
        if (!playlistManager.isTransientActive()) persist();
    }

    private void persist() {
        host.persistPlaylists();
    }
}
