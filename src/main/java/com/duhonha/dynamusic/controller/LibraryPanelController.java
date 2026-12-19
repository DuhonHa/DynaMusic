package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.model.AppMode;
import com.duhonha.dynamusic.service.FfmpegLocator;
import com.duhonha.dynamusic.service.MusicService;
import com.duhonha.dynamusic.tags.TrackTagStore;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.binding.Bindings;
import javafx.beans.binding.ObjectBinding;
import javafx.beans.property.BooleanProperty;
import javafx.beans.property.ObjectProperty;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.SimpleBooleanProperty;
import javafx.beans.property.SimpleObjectProperty;
import javafx.beans.property.SimpleStringProperty;
import javafx.beans.property.StringProperty;
import javafx.concurrent.Task;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.Toggle;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.control.Tooltip;
import javafx.scene.control.TreeItem;
import javafx.scene.control.TreeView;
import javafx.scene.input.KeyCode;
import javafx.scene.input.KeyCodeCombination;
import javafx.scene.input.KeyCombination;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.stage.DirectoryChooser;
import javafx.util.Duration;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

public final class LibraryPanelController {

    private static final Duration SEARCH_DEBOUNCE = Duration.millis(200);
    private static final long TYPE_AHEAD_TIMEOUT_MILLIS = 1000;
    private static final int TAG_BATCH = 200;
    private static final String CHANGE_FOLDER = "Change music folder";
    private static final KeyCodeCombination FIND = new KeyCodeCombination(KeyCode.F, KeyCombination.SHORTCUT_DOWN);

    private static final ExecutorService SCAN_EXECUTOR = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "library-scan");
        thread.setDaemon(true);
        return thread;
    });

    interface Host extends LibraryCell.Host, BrowsePanelController.Host {
        SessionConfig session();

        void saveSession();

        void startPreview(File file);

        boolean pasteYoutubeLink();

        MusicService musicService();
    }


    @FXML private TextField txtSearch;
    @FXML private TreeView<File> treeFiles;
    @FXML private VBox emptyState;
    @FXML private Label lblEmptyHint;
    @FXML private Label loadingLabel;
    @FXML private ToggleGroup viewGroup;
    @FXML private ToggleButton btnFolders;
    @FXML private ToggleButton btnAlbums;
    @FXML private ToggleButton btnArtists;
    @FXML private Label lblViewStatus;
    @FXML private Button btnFolderChip;
    @FXML private StackPane foldersStack;
    @FXML private Node browsePanel;
    @FXML private BrowsePanelController browsePanelController;

    private Host host;
    private Runnable showLibrary = () -> { };
    private Runnable showSession = () -> { };
    private TrackTagStore tags;
    private final Tooltip chipTip = new Tooltip();
    private Scene findScene;
    private File rootFolder;
    private final LibraryRootSelection libraryRoot = new LibraryRootSelection();
    private final StringProperty rootFolderPath = new SimpleStringProperty("");
    private final ObjectProperty<LibraryView> selectedView = new SimpleObjectProperty<>(LibraryView.FOLDERS);
    private ObjectBinding<LibraryView> shownView;
    private File pendingReveal;
    private final AtomicInteger scanGeneration = new AtomicInteger();
    private final BooleanProperty loading = new SimpleBooleanProperty();
    private final PauseTransition searchDebounce = new PauseTransition(SEARCH_DEBOUNCE);
    private final TypeAheadMatcher typeAhead = new TypeAheadMatcher(System::currentTimeMillis, TYPE_AHEAD_TIMEOUT_MILLIS);

    void attach(Host host, ReadOnlyObjectProperty<AppMode> mode, Runnable showLibrary, Runnable showSession) {
        this.host = host;
        this.showLibrary = showLibrary;
        this.showSession = showSession;
        tags = host.musicService().tags();
        tags.onLoaded(this::onTagsLoaded);
        btnFolderChip.setTooltip(chipTip);
        attachSearch();
        attachViews(host, mode);
        emptyState.visibleProperty().bind(treeFiles.rootProperty().isNull().and(loading.not()));
        loadingLabel.visibleProperty().bind(treeFiles.rootProperty().isNull().and(loading));
        treeFiles.visibleProperty().bind(treeFiles.rootProperty().isNotNull());
        searchDebounce.setOnFinished(e -> rebuildTree());
        txtSearch.textProperty().addListener((obs, oldVal, newVal) -> onSearchChanged(newVal));
        treeFiles.setCellFactory(tv -> new LibraryCell(host, tags));
        FfmpegLocator.onResolved(() -> Platform.runLater(treeFiles::refresh));
        treeFiles.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.ENTER) {
                selectedItem().filter(File::isFile).ifPresent(file -> {
                    host.playNow(file, null);
                    e.consume();
                });
            }
        });
        treeFiles.addEventHandler(KeyEvent.KEY_TYPED, this::onTypeAhead);
        treeFiles.setOnMouseClicked(e -> {
            if (e.getClickCount() == 2) {
                selectedItem().filter(file -> !file.isDirectory()).ifPresent(host::startPreview);
            }
        });
    }

    private void attachSearch() {
        txtSearch.setOnKeyPressed(e -> {
            if (e.getCode() != KeyCode.ESCAPE || txtSearch.getText().isEmpty()) return;
            txtSearch.clear();
            e.consume();
        });
        txtSearch.sceneProperty().addListener((obs, previous, scene) -> {
            if (scene == null || scene == findScene) return;
            findScene = scene;
            scene.addEventFilter(KeyEvent.KEY_PRESSED, this::onFindShortcut);
        });
    }

    private void onFindShortcut(KeyEvent e) {
        if (!FIND.match(e)) return;
        showLibrary.run();
        if (shownView.get().browses()) btnFolders.setSelected(true);
        Platform.runLater(() -> {
            txtSearch.requestFocus();
            txtSearch.selectAll();
        });
        e.consume();
    }

    private void onTagsLoaded() {
        treeFiles.refresh();
        if (!txtSearch.getText().isBlank()) searchDebounce.playFromStart();
    }

    private void requestTags(TreeItem<File> root) {
        List<File> files = new ArrayList<>();
        collectFiles(root, files);
        for (int from = 0; from < files.size(); from += TAG_BATCH) {
            tags.request(files.subList(from, Math.min(from + TAG_BATCH, files.size())));
        }
    }

    private static void collectFiles(TreeItem<File> node, List<File> files) {
        if (node == null) return;
        if (node.getValue() != null && node.getValue().isFile()) files.add(node.getValue());
        node.getChildren().forEach(child -> collectFiles(child, files));
    }

    private void attachViews(Host host, ReadOnlyObjectProperty<AppMode> mode) {
        btnFolders.setUserData(LibraryView.FOLDERS);
        btnAlbums.setUserData(LibraryView.ALBUMS);
        btnArtists.setUserData(LibraryView.ARTISTS);
        viewGroup.selectedToggleProperty().addListener((obs, previous, chosen) -> onViewChosen(previous, chosen));
        shownView = Bindings.createObjectBinding(
                () -> LibraryView.effective(mode.get(), selectedView.get()), mode, selectedView);
        browsePanelController.attach(host, libraryRoot.property(), this::onOpenFolder);
        shownView.addListener((obs, previous, current) -> showView(current));
        browsePanelController.statusProperty().addListener((obs, previous, current) -> refreshViewStatus());
        rootFolderPath.addListener((obs, previous, current) -> refreshViewStatus());
        showView(shownView.get());
    }

    private void onViewChosen(Toggle previous, Toggle chosen) {
        if (chosen == null) {
            viewGroup.selectToggle(previous);
            return;
        }
        selectedView.set((LibraryView) chosen.getUserData());
    }

    private void showView(LibraryView view) {
        boolean folders = !view.browses();
        foldersStack.setVisible(folders);
        foldersStack.setManaged(folders);
        txtSearch.setVisible(folders);
        txtSearch.setManaged(folders);
        browsePanel.setVisible(!folders);
        browsePanel.setManaged(!folders);
        browsePanelController.show(view);
        refreshViewStatus();
    }

    private void refreshViewStatus() {
        String path = rootFolderPath.get();
        boolean browsing = shownView.get().browses();
        btnFolderChip.setText(path.isEmpty() ? "📂 Choose music folder" : "📂 " + path);
        chipTip.setText(path.isEmpty() ? CHANGE_FOLDER : path + "\n" + CHANGE_FOLDER);
        lblViewStatus.setText(browsing ? shownView.get().status(path, browsePanelController.statusProperty().get()) : "");
        lblViewStatus.setVisible(browsing);
        lblViewStatus.setManaged(browsing);
    }

    private void onSearchChanged(String text) {
        if (text == null || text.isBlank()) {
            searchDebounce.stop();
            rebuildTree();
        } else {
            searchDebounce.playFromStart();
        }
    }

    private void onTypeAhead(KeyEvent e) {
        String typed = e.getCharacter();
        if (typed.length() != 1 || e.isShortcutDown() || e.isAltDown() || e.isMetaDown()) return;
        char letter = typed.charAt(0);
        boolean spaceInPrefix = letter == ' ' && typeAhead.hasPending();
        if (Character.isISOControl(letter) || (Character.isWhitespace(letter) && !spaceInPrefix)) return;
        List<String> names = visibleNames();
        int match = typeAhead.next(names, treeFiles.getSelectionModel().getSelectedIndex(), letter);
        if (match == TypeAheadMatcher.NOT_FOUND) return;
        treeFiles.getSelectionModel().select(match);
        treeFiles.scrollTo(match);
        e.consume();
    }

    private List<String> visibleNames() {
        int rows = treeFiles.getExpandedItemCount();
        List<String> names = new ArrayList<>(rows);
        for (int row = 0; row < rows; row++) {
            File file = treeFiles.getTreeItem(row).getValue();
            names.add(file == null ? "" : file.getName());
        }
        return names;
    }

    ReadOnlyObjectProperty<TreeItem<File>> selection() {
        return treeFiles.getSelectionModel().selectedItemProperty();
    }

    Optional<File> selectedItem() {
        TreeItem<File> selected = treeFiles.getSelectionModel().getSelectedItem();
        return selected == null ? Optional.empty() : Optional.ofNullable(selected.getValue());
    }

    void restoreFolder(String path, String libraryRootPath) {
        libraryRoot.restore(libraryRootPath);
        libraryRoot.current().ifPresent(root -> host.session().setLibraryRoot(root.getAbsolutePath()));
        if (path == null) return;
        File last = new File(path);
        if (!last.isDirectory()) return;
        rootFolder = last;
        rootFolderPath.set(last.getAbsolutePath());
        host.session().setLastFolderPath(path);
        Platform.runLater(this::rebuildTree);
    }

    void openFolder() {
        onOpenFolder();
    }

    @FXML
    private void onOpenFolder() {
        DirectoryChooser chooser = new DirectoryChooser();
        chooser.setTitle("Select music folder");
        String lastPath = host.session().getLastFolderPath();
        if (lastPath != null) {
            File last = new File(lastPath);
            if (last.isDirectory()) chooser.setInitialDirectory(last);
        }
        File chosen = chooser.showDialog(null);
        if (libraryRoot.choose(chosen)) host.session().setLibraryRoot(chosen.getAbsolutePath());
        showFolder(chosen);
    }

    @FXML
    private void onTrySession() {
        showSession.run();
    }

    @FXML
    private void onPasteYoutubeLink() {
        if (host.pasteYoutubeLink()) return;
        lblEmptyHint.setVisible(true);
        lblEmptyHint.setManaged(true);
    }

    void showFolder(File folder) {
        if (folder == null || !folder.isDirectory()) return;
        rootFolder = folder;
        rootFolderPath.set(folder.getAbsolutePath());
        host.session().setLastFolderPath(folder.getAbsolutePath());
        host.saveSession();
        searchDebounce.stop();
        txtSearch.clear();
        treeFiles.setRoot(null);
        rebuildTree();
    }

    void reveal(File file) {
        Optional<File> root = LibraryRoot.rootFor(rootFolder, file);
        if (root.isEmpty()) return;
        if (rootFolder == null || !LibraryRoot.isSameFile(root.get(), rootFolder)) {
            showFolder(root.get());
            pendingReveal = file;
        } else if (!txtSearch.getText().isEmpty()) {
            pendingReveal = file;
            txtSearch.clear();
        } else if (loading.get()) {
            pendingReveal = file;
        } else {
            select(file);
        }
    }

    private void select(File file) {
        TreeItem<File> item = findItem(treeFiles.getRoot(), file);
        if (item == null) return;
        for (TreeItem<File> parent = item.getParent(); parent != null; parent = parent.getParent()) {
            parent.setExpanded(true);
        }
        treeFiles.getSelectionModel().select(item);
        treeFiles.scrollTo(treeFiles.getRow(item));
    }

    private static TreeItem<File> findItem(TreeItem<File> node, File target) {
        if (node == null) return null;
        if (node.getValue() != null && LibraryRoot.isSameFile(node.getValue(), target)) return node;
        for (TreeItem<File> child : node.getChildren()) {
            TreeItem<File> found = findItem(child, target);
            if (found != null) return found;
        }
        return null;
    }

    private void rebuildTree() {
        if (rootFolder == null) return;
        int generation = scanGeneration.incrementAndGet();
        LibraryScanner scanner = new LibraryScanner(
                new LibraryFilter(txtSearch.getText()), () -> scanGeneration.get() != generation,
                file -> FolderTrackText.title(tags.peek(file)));
        File folder = rootFolder;
        loading.set(true);
        Task<TreeItem<File>> scan = new Task<>() {
            @Override
            protected TreeItem<File> call() {
                return scanner.scan(folder);
            }
        };
        scan.setOnSucceeded(e -> applyScan(generation, scan.getValue()));
        scan.setOnFailed(e -> abandonScan(generation));
        SCAN_EXECUTOR.execute(scan);
    }

    private void applyScan(int generation, TreeItem<File> root) {
        if (generation != scanGeneration.get()) return;
        loading.set(false);
        treeFiles.setRoot(root);
        requestTags(root);
        if (pendingReveal == null) return;
        File file = pendingReveal;
        pendingReveal = null;
        select(file);
    }

    private void abandonScan(int generation) {
        if (generation != scanGeneration.get()) return;
        loading.set(false);
        pendingReveal = null;
    }
}
