package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.audio.AudioFormat;
import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingModel;
import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.service.AudioFileCollector;
import com.duhonha.dynamusic.service.FfmpegLocator;
import com.duhonha.dynamusic.service.M3uPlaylist;
import com.duhonha.dynamusic.service.MusicService;
import com.duhonha.dynamusic.service.PlaylistImport;
import com.duhonha.dynamusic.service.PlaylistManager;
import com.duhonha.dynamusic.tags.TrackLengthStore;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.input.Clipboard;
import javafx.scene.input.ClipboardContent;
import javafx.scene.input.Dragboard;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.StackPane;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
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
    private static final String EXPORT_TEXT = "Export";
    private static final String EXPORT_SAVED_TEXT = "Saved";
    private static final KeyCombination COPY = new KeyCodeCombination(KeyCode.C, KeyCombination.SHORTCUT_DOWN);

    private final PauseTransition exportFeedback = new PauseTransition(Duration.seconds(1.5));

    @FXML private ComboBox<String> cmbPlaylist;
    @FXML private ListView<PlaylistRow> lstPlaylistTracks;
    @FXML private Label lblTrackCounter;
    @FXML private Button btnSaveQueue;
    @FXML private Button btnExportPlaylist;
    @FXML private Button btnRenamePlaylist;
    @FXML private Button btnDeletePlaylist;
    @FXML private Button btnAddToPlaylist;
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
    private final TrackLengthStore lengths = new TrackLengthStore(Platform::runLater);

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
        lengths.onLoaded(this::refreshRowLabels);
        watchLibrarySelection();
        FfmpegLocator.onResolved(() -> Platform.runLater(lstPlaylistTracks::refresh));
        lstPlaylistTracks.setPlaceholder(emptyListHint());
        installExport();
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

    void revealPlaying() {
        File playing = playingPlaylistTrack();
        int index = playlistManager.currentDisplayIndex();
        if (playing == null || index < 0 || index >= lstPlaylistTracks.getItems().size()) return;
        RowRange visible = VisibleRows.of(lstPlaylistTracks);
        if (!visible.contains(index)) lstPlaylistTracks.scrollTo(PlayingRowScroll.topIndexFor(index, visible));
        lstPlaylistTracks.getSelectionModel().select(index);
    }

    private String counterText() {
        String counter = playlistManager.counterLabel();
        List<PlaylistItem> items = playlistManager.getActiveItems();
        if (items.isEmpty()) return counter;
        long total = 0;
        for (PlaylistItem item : items) {
            OptionalLong length = lengths.peek(new File(item.getPath()));
            if (length.isEmpty()) return counter;
            total += length.getAsLong();
        }
        return counter + " · " + DurationText.total(total);
    }

    private void refreshAddButton() {
        Optional<File> selected = host.selectedLibraryItem();
        btnAddToPlaylist.setText(AddSelectedLabel.of(selected));
        btnAddToPlaylist.setDisable(selected.isEmpty());
    }

    private void watchLibrarySelection() {
        lstPlaylistTracks.sceneProperty().addListener((obs, oldScene, scene) -> {
            if (scene == null) return;
            scene.addEventFilter(MouseEvent.MOUSE_RELEASED, e -> Platform.runLater(this::refreshAddButton));
            scene.addEventFilter(KeyEvent.KEY_RELEASED, e -> Platform.runLater(this::refreshAddButton));
        });
    }

    private List<PlaylistRow> activeRows() {
        List<PlaylistItem> items = playlistManager.getActiveItems();
        List<String> sections = playlistManager.isTransientActive()
                ? FolderSections.of(items.stream().map(item -> new File(item.getPath())).toList())
                : List.of();
        List<PlaylistRow> rows = new ArrayList<>(items.size());
        for (int i = 0; i < items.size(); i++) {
            PlaylistItem item = items.get(i);
            PlaylistRow row = PlaylistRow.of(item, host.musicService().tags().peek(new File(item.getPath())),
                    lengths.peek(new File(item.getPath())));
            rows.add(sections.isEmpty() ? row : row.inSection(sections.get(i)));
        }
        return rows;
    }

    private void requestTags() {
        List<File> files = playlistManager.getActiveItems().stream()
                .map(item -> new File(item.getPath()))
                .toList();
        host.musicService().tags().request(files);
        lengths.request(files);
    }

    private void refreshRowLabels() {
        List<PlaylistRow> rows = activeRows();
        for (int i = 0; i < rows.size() && i < lstPlaylistTracks.getItems().size(); i++) {
            PlaylistRow row = rows.get(i);
            if (!row.equals(lstPlaylistTracks.getItems().get(i))) lstPlaylistTracks.getItems().set(i, row);
        }
        lblTrackCounter.setText(counterText());
    }

    private void refreshPlayingState() {
        lstPlaylistTracks.refresh();
        lblTrackCounter.setText(counterText());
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
            boolean noSavedPlaylist = cmbPlaylist.getValue() == null || playlistManager.isTransientActive();
            btnRenamePlaylist.setDisable(noSavedPlaylist);
            btnExportPlaylist.setDisable(noSavedPlaylist);
            btnDeletePlaylist.setDisable(noSavedPlaylist);
            requestTags();
            refreshAddButton();
            selectTrackRow(selected);
            lstPlaylistTracks.refresh();

            lblTrackCounter.setText(counterText());
        } finally {
            refreshing = false;
        }
    }

    Optional<String> promptNewName() {
        Optional<String> created = NamePrompt.ask(window(), "New playlist", "Name:", "").flatMap(name -> {
            if (playlistManager.createPlaylist(name) == null) {
                warn(NAME_REJECTED_MESSAGE);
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

    void playFolders(List<File> dropped) {
        List<File> items = withoutPlaylists(dropped);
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
        NamePrompt.ask(window(), "Rename playlist", "New name:", current).ifPresent(name -> {
            if (!playlistManager.renamePlaylist(current, name)) {
                warn(NAME_REJECTED_MESSAGE);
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
        int count = playlistManager.getPlaylists().stream()
            .filter(p -> p.getName().equals(name))
            .findFirst()
            .map(p -> p.getPaths().size())
            .orElse(0);
        if (count > 0 && !ThemedDialog.ask(window(), "Delete playlist", "Delete \"" + name + "\"?",
                "Its " + (count == 1 ? "1 track leaves" : count + " tracks leave")
                        + " the playlist. The files stay on disk.", "Delete playlist", "Cancel")) {
            return;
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

    private void addDroppedToPlaylist(List<File> files) {
        List<File> dropped = withoutPlaylists(files);
        if (dropped.isEmpty()) return;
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
        ThemedDialog.inform(window(), "No audio files", "No audio files found there.",
                "DynaMusic plays " + AudioFormat.displayList() + ".");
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

    void importPlaylists(List<File> files) {
        List<File> playlists = files.stream()
                .filter(M3uPlaylist::isPlaylistFile)
                .filter(file -> !PlaylistExport.isExportFile(file))
                .toList();
        if (playlists.isEmpty()) return;
        Optional<Path> root = libraryRoot();
        CompletableFuture.supplyAsync(() -> PlaylistImport.readAll(playlists, root), ioExecutor)
                .whenComplete((results, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        warn("Couldn't read the playlist: " + error.getMessage());
                        return;
                    }
                    confirmImport(results);
                }));
    }

    private List<File> withoutPlaylists(List<File> dropped) {
        List<File> playlists = dropped.stream().filter(M3uPlaylist::hasPlaylistExtension).toList();
        if (playlists.isEmpty()) return dropped;
        importPlaylists(playlists);
        return dropped.stream().filter(file -> !M3uPlaylist.hasPlaylistExtension(file)).toList();
    }

    private Optional<Path> libraryRoot() {
        String root = host.session().getLibraryRoot();
        if (root == null || root.isBlank()) return Optional.empty();
        try {
            return Optional.of(Path.of(root));
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    private void confirmImport(List<PlaylistImport.Result> results) {
        List<PlaylistImport.Result> readable = results.stream().filter(result -> !result.failed()).toList();
        if (readable.isEmpty() && results.isEmpty()) return;
        List<String> names = new ArrayList<>();
        for (PlaylistImport.Result result : readable) {
            names.add(ImportSummary.freeName(result.suggestedName(),
                    candidate -> playlistManager.findByName(candidate).isPresent()
                            || names.stream().anyMatch(candidate::equalsIgnoreCase)));
        }
        String heading = ImportSummary.header(readable.size());
        String body = ImportSummary.body(results, names);
        if (readable.isEmpty()) {
            ThemedDialog.inform(window(), PlaylistFiles.IMPORT_TITLE, heading, body);
            return;
        }
        if (!ThemedDialog.ask(window(), PlaylistFiles.IMPORT_TITLE, heading, body, "Import", "Cancel")) return;
        String first = null;
        for (int i = 0; i < readable.size(); i++) {
            if (playlistManager.createPlaylist(names.get(i)) == null) continue;
            playlistManager.addItems(names.get(i), readable.get(i).items());
            if (first == null) first = names.get(i);
        }
        if (first == null) return;
        activatePlaylist(first);
        refresh();
        persist();
    }

    private void installExport() {
        btnExportPlaylist.setOnDragDetected(event -> {
            exportSelected().ifPresent(file -> {
                Dragboard board = btnExportPlaylist.startDragAndDrop(TransferMode.COPY);
                ClipboardContent content = new ClipboardContent();
                content.putFiles(List.of(file));
                board.setContent(content);
            });
            event.consume();
        });
        cmbPlaylist.addEventFilter(KeyEvent.KEY_PRESSED, event -> {
            if (!COPY.match(event)) return;
            copyExportToClipboard();
            event.consume();
        });
    }

    @FXML
    private void onImportPlaylists() {
        importFromDialog();
    }

    void importFromDialog() {
        List<File> files = PlaylistFiles.chooseToImport(window(), host.session());
        if (files.isEmpty()) return;
        host.saveSession();
        importPlaylists(files);
    }

    @FXML
    private void onExportPlaylist() {
        exportToDialog();
    }

    void exportToDialog() {
        String name = cmbPlaylist.getValue();
        if (name == null || playlistManager.isTransientActive()) return;
        playlistManager.findByName(name).ifPresent(playlist -> {
            Optional<File> target = PlaylistFiles.chooseExportTarget(window(), host.session(), playlist.getName());
            if (target.isEmpty()) return;
            host.saveSession();
            try {
                M3uPlaylist.write(target.get().toPath(), playlist.getItems());
            } catch (IOException e) {
                warn("Could not export the playlist: " + e.getMessage());
                return;
            }
            btnExportPlaylist.setText(EXPORT_SAVED_TEXT);
            exportFeedback.setOnFinished(e -> btnExportPlaylist.setText(EXPORT_TEXT));
            exportFeedback.playFromStart();
        });
    }

    private Window window() {
        return lstPlaylistTracks.getScene() == null ? null : lstPlaylistTracks.getScene().getWindow();
    }

    private void warn(String message) {
        ThemedDialog.inform(window(), "DynaMusic", message, null);
    }

    private boolean copyExportToClipboard() {
        Optional<File> file = exportSelected();
        file.ifPresent(exported -> {
            ClipboardContent content = new ClipboardContent();
            content.putFiles(List.of(exported));
            Clipboard.getSystemClipboard().setContent(content);
        });
        return file.isPresent();
    }

    private Optional<File> exportSelected() {
        String name = cmbPlaylist.getValue();
        if (name == null || playlistManager.isTransientActive()) return Optional.empty();
        return playlistManager.findByName(name).flatMap(playlist -> {
            try {
                return Optional.of(PlaylistExport.write(playlist.getName(), playlist.getItems()));
            } catch (IOException e) {
                String message = "Could not export the playlist: " + e.getMessage();
                Platform.runLater(() -> warn(message));
                return Optional.empty();
            }
        });
    }
}
