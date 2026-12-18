package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.component.IconButton;
import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.config.SessionConfigManager;
import com.duhonha.dynamusic.plugin.PluginManager;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingModel;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.model.RepeatMode;
import com.duhonha.dynamusic.model.Playlist;
import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.model.Scene;
import com.duhonha.dynamusic.service.AppShutdown;
import com.duhonha.dynamusic.service.MusicService;
import com.duhonha.dynamusic.service.PlaylistManager;
import com.duhonha.dynamusic.service.ReleaseNotes;
import com.duhonha.dynamusic.service.UpdateChecker;
import com.duhonha.dynamusic.service.UpdateManager;
import com.duhonha.dynamusic.service.playback.PlaybackShutdown;
import javafx.animation.Animation;
import javafx.animation.PauseTransition;
import javafx.application.HostServices;
import javafx.application.Platform;
import javafx.beans.value.ObservableBooleanValue;
import javafx.fxml.FXML;
import javafx.scene.control.SplitPane;
import javafx.scene.control.Tab;
import javafx.scene.control.TabPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.stage.Window;
import javafx.util.Duration;

import java.io.File;
import java.util.List;
import java.util.Optional;

public class PlayerController implements SceneHost, UpdateBarController.Host, SceneBarController.Host,
        AmbianceToolbarController.Host, LiveAuraController.Host, MoodPanelController.Host,
        LibraryPanelController.Host, PlaylistPanelController.Host, YouTubeBarController.Host,
        NowPlayingBarController.Host, AudioSettingsController.Host, MainMenuController.Host {

    private static final String CAFECITO_URL = "https://cafecito.app/duhonha";
    private HostServices hostServices;

    // Layout
    @FXML private VBox mainRoot;
    @FXML private SplitPane mainSplit;
    @FXML private VBox leftPanel;
    @FXML private VBox libraryRail;
    @FXML private IconButton btnCollapseLibrary;
    @FXML private IconButton btnExpandLibrary;

    @FXML private UpdateBarController updateBarController;
    @FXML private SceneBarController sceneBarController;
    @FXML private AmbianceToolbarController ambianceToolbarController;
    @FXML private MainMenuController mainMenuController;
    private final AudioSettingsController audioSettingsController = new AudioSettingsController();
    @FXML private ModeSwitchController modeSwitchController;

    @FXML private MoodPanelController moodPanelController;
    @FXML private LiveAuraController liveAuraController;

    @FXML private NowPlayingBarController nowPlayingBarController;

    // T-10: TabPane de modos
    @FXML private TabPane modeTabPane;
    @FXML private Tab playlistsTab;
    @FXML private Tab pluginsTab;
    @FXML private VBox pluginsList;

    @FXML private PlaylistPanelController playlistPanelController;

    @FXML private LibraryPanelController libraryPanelController;
    @FXML private YouTubeBarController youTubeBarController;

    private final MusicService musicService = new MusicService();
    private final SessionConfigManager manager = new SessionConfigManager();
    private final SessionConfig sessionConfig = new SessionConfig();
    private final AmbianceCoordinator ambiance = new AmbianceCoordinator(
            sessionConfig, () -> manager.save(sessionConfig), this::liveSlot, this::refreshSceneEditorBackground);
    private final ModeShell modeShell = new ModeShell(musicService, ambiance, sessionConfig, () -> manager.save(sessionConfig));
    private SceneEditorController sceneEditor;
    private LibraryVisibility libraryVisibility;
    private LibraryModes libraryModes;

    private boolean applyingSession = false;

    private final PauseTransition saveDebounce = new PauseTransition(Duration.millis(400));
    private Runnable trayCleanup = () -> { };
    private final AppShutdown appShutdown = new AppShutdown(List.of(
            musicService::stopOutputWatch,
            new PlaybackShutdown(musicService::playersForShutdown)::run,
            () -> { if (saveDebounce.getStatus() == Animation.Status.RUNNING) manager.save(sessionConfig); },
            () -> ambiance.plugins().shutdown(),
            () -> trayCleanup.run(),
            () -> UpdateManager.get().launchPendingInstaller(), AppShutdown::exit));

    private final MoodTrackLoader trackLoader = new MoodTrackLoader(
            musicService, sessionConfig, () -> manager.save(sessionConfig),
            () -> moodPanelController.activeMood(), this::refreshMoodState);

    private final PlaylistManager playlistManager = new PlaylistManager();
    private final NowPlayingModel nowPlaying = new NowPlayingModel();
    private final LastListenTrack lastListenTrack = new LastListenTrack();
    private final NowPlayingTracker nowPlayingTracker = new NowPlayingTracker(
            musicService::playbackState, playlistManager::getActivePlaylistName, nowPlaying,
            () -> modeShell.isListen(), lastListenTrack::placeholder);
    private final PlaylistPlayback playlistPlayback = new PlaylistPlayback(
            musicService, playlistManager, this::enterMode, this::refreshPlaylistView);
    private final ActiveTransport transport = new ActiveTransport(musicService, playlistPlayback::startCurrent, () -> !modeShell.isListen(),
            () -> enterMode(MusicService.PlaybackMode.MOOD));
    private final RepeatSettings repeatSettings = new RepeatSettings(
            mode -> musicService.setLoop(mode.repeatsTrack()), playlistManager::setRepeat,
            mode -> musicService.setOnDemandLoop(mode.repeatsTrack()),
            mode -> musicService.setPreviewLoop(mode.repeatsTrack()));

    private final FileOpener fileOpener = new FileOpener(
            this::playNow, folder -> libraryPanelController.showFolder(folder),
            file -> libraryPanelController.reveal(file),
            this::playFolders, files -> playlistPanelController.importPlaylists(files),
            files -> sceneBarController.importScenes(files));

    private void playFolders(List<File> folders) {
        if (!modeShell.isListen()) modeTabPane.getSelectionModel().select(playlistsTab);
        playlistPanelController.playFolders(folders);
    }

    @FXML
    public void initialize() {
        libraryVisibility = new LibraryVisibility(mainSplit, leftPanel, libraryRail, btnCollapseLibrary, btnExpandLibrary,
                this::onLibraryDividerMoved);
        libraryModes = new LibraryModes(libraryVisibility, modeShell.modeProperty().get(), this::rememberListenLibrary);
        new ResponsiveLayout(mainRoot, libraryVisibility)
                .onCompactChanged(nowPlayingBarController::setCompact);
        musicService.setOnPlaybackChanged(nowPlayingTracker::sync);
        youTubeBarController.attach(this);
        updateBarController.attach(this, modeShell.modeProperty());
        sceneBarController.attach(this);
        PluginBridge.attach(ambiance.plugins(), this, nowPlayingBarController, mainMenuController, mainRoot);
        ambianceToolbarController.attach(this);
        audioSettingsController.attach(this);
        mainMenuController.attach(this);
        liveAuraController.attach(this);
        moodPanelController.attach(this);
        libraryPanelController.attach(this, modeShell.modeProperty());
        playlistPanelController.attach(this);
        PluginsPanel.attach(pluginsList, ambiance.plugins());
        nowPlaying.snapshotProperty().addListener((obs, oldValue, newValue) -> rememberListenTrack(newValue));
        nowPlayingBarController.attach(this);
        modeShell.modeProperty().addListener((obs, oldMode, newMode) -> nowPlayingTracker.sync());
        modeShell.modeProperty().addListener((obs, oldMode, newMode) -> libraryModes.enter(newMode));
        nowPlayingTracker.sync();
        liveAuraController.refresh();
        modeShell.install(mainRoot, modeTabPane, modeSwitchController, () -> updateWindowMood(moodPanelController.activeMood()));

        saveDebounce.setOnFinished(e -> manager.save(sessionConfig));

        ambiance.setAudioSource(musicService::getAudioFeatures);

        if (modeTabPane != null) {
            modeTabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
                if (applyingSession || newTab == null || !modeShell.tabsFollowSession() || newTab == pluginsTab) return;
                boolean isPlaylist = newTab == playlistsTab;
                sessionConfig.setActiveMode(isPlaylist ? "playlist" : "mood");
                manager.save(sessionConfig);
                if (isPlaylist) playlistPanelController.refresh();
            });
        }

        WindowFileDrop.install(mainRoot, fileOpener::open, youTubeBarController::offerLink);

        Platform.runLater(() -> {
            updateWindowMood(moodPanelController.activeMood());
            if (sessionConfig.isAmbianceIntroduced()) modeShell.whenSession(ambiance::open);
        });
    }

    @Override
    public void slotBackgroundEdited() {
        manager.save(sessionConfig);
        ambiance.applyBackgroundIfChanged(liveSlot());
        refreshSceneEditorBackground();
    }

    private void refreshCards() {
        moodPanelController.refreshCards();
        liveAuraController.refresh();
    }

    @Override
    public void liveAuraEdited(AuraSlot slot) {
        onAuraEdited(slot);
        if (sceneEditor != null) sceneEditor.refreshAuras();
    }

    public void toggleLastUsedPlayer() {
        if (shouldResumeLastTrack() && resumeLastTrack()) return;
        if (shouldStartPlaylist() && playlistPlayback.startCurrent()) return;
        transport.togglePlayPause();
    }

    private boolean shouldResumeLastTrack() {
        return modeShell.isListen() && musicService.activeSource() == NowPlayingSource.MOOD && !musicService.isPlaying();
    }

    private boolean resumeLastTrack() {
        Optional<LastListenTrack.Resume> resume = lastListenTrack.takePending();
        if (resume.isEmpty()) return false;
        File file = resume.get().file();
        if (!file.isFile()) {
            nowPlayingTracker.sync();
            return false;
        }
        if (resume.get().playlist() != null && resumeInPlaylist(resume.get().playlist(), file)) return true;
        playNow(file, null);
        return true;
    }

    private boolean resumeInPlaylist(String name, File file) {
        if (playlistManager.findByName(name).isEmpty()) return false;
        playlistManager.setActivePlaylist(name);
        sessionConfig.setActivePlaylistName(name);
        playlistPanelController.selectPlaylist(name);
        List<String> paths = playlistManager.getActivePaths();
        for (int i = 0; i < paths.size(); i++) {
            if (new File(paths.get(i)).equals(file)) {
                Optional<File> start = playlistManager.startAt(i);
                if (start.isEmpty()) return false;
                playlistPlayback.play(start.get());
                refreshPlaylistView();
                return true;
            }
        }
        return false;
    }

    private void rememberListenTrack(NowPlaying now) {
        String playlist = playlistManager.isTransientActive() ? null : playlistManager.getActivePlaylistName();
        if (!lastListenTrack.remember(now, playlist)) return;
        sessionConfig.setLastListenTrack(lastListenTrack.path(), lastListenTrack.playlist());
        saveDebounce.playFromStart();
    }

    private boolean shouldStartPlaylist() {
        return (modeShell.isListen() || modeTabPane.getSelectionModel().getSelectedItem() == playlistsTab)
                && musicService.activeSource() == NowPlayingSource.MOOD
                && !musicService.isPlaying();
    }

    @Override
    public void playbackProgress(Duration current, Duration total) {
        if (musicService.getPlaybackMode() == MusicService.PlaybackMode.MOOD) moodPanelController.showProgress(current, total);
    }

    @Override
    public void togglePlayback() {
        toggleLastUsedPlayer();
    }

    @Override
    public void playPrevious() {
        playlistPlayback.previous();
    }

    @Override
    public void playNext() {
        playlistPlayback.next();
    }

    @Override
    public boolean isShuffleOn() {
        return playlistManager.isShuffle();
    }

    @Override
    public void setShuffle(boolean on) {
        playlistManager.setShuffle(on);
        refreshPlaylistView();
    }

    @Override
    public RepeatMode repeatMode(NowPlayingSource source) {
        return repeatSettings.modeOf(source);
    }

    @Override
    public RepeatMode cycleRepeat(NowPlayingSource source) {
        RepeatMode mode = repeatSettings.cycle(source);
        sessionConfig.setRepeatMode(source, mode);
        manager.save(sessionConfig);
        return mode;
    }

    public boolean moodKeysEnabled() {
        return MoodShortcuts.enabled(sessionConfig.getAppMode());
    }

    private void restoreRepeatModes(SessionConfig saved) {
        for (NowPlayingSource source : NowPlayingSource.values()) {
            if (!source.isRepeatable()) continue;
            repeatSettings.set(source, saved.getRepeatMode(source));
            sessionConfig.setRepeatMode(source, repeatSettings.modeOf(source));
        }
    }

    @Override
    public void seekActive(double fraction) {
        transport.seek(fraction);
    }

    @Override
    public boolean canSwitchTrack(TrackType type) {
        return type != null && musicService.isLoaded(type)
                && musicService.getPlaybackMode() == MusicService.PlaybackMode.MOOD;
    }

    @Override
    public void switchTrack(TrackType type) {
        switchTrack(type, true);
    }

    @Override
    public void switchTrack(TrackType type, boolean startPlaying) {
        if (type == null || !musicService.isLoaded(type)) return;
        boolean fromOtherSource = musicService.getPlaybackMode() != MusicService.PlaybackMode.MOOD;
        if (!fromOtherSource && type == moodPanelController.activeMood() && musicService.getCurrentTrack() == type) {
            if (!musicService.isPlaying()) musicService.fadeInAndPlay();
            moodPanelController.refreshButtonStates();
            return;
        }
        boolean play = startPlaying || musicService.isPlaying();
        enterMode(MusicService.PlaybackMode.MOOD);
        musicService.switchTrack(type, play);
        moodPanelController.setActiveMood(type);
        updateWindowMood(type);
        ambiance.activateSlot(AuraSlot.of(type));
        liveAuraController.refresh();
        moodPanelController.refreshButtonStates();
    }

    private boolean usesOnDemandAura() {
        MusicService.PlaybackMode mode = musicService.getPlaybackMode();
        return mode == MusicService.PlaybackMode.ON_DEMAND || mode == MusicService.PlaybackMode.PLAYLIST;
    }

    @Override
    public AuraSlot liveSlot() {
        return usesOnDemandAura() ? AuraSlot.ON_DEMAND : AuraSlot.of(moodPanelController.activeMood());
    }

    private void enterMode(MusicService.PlaybackMode target) {
        musicService.setPlaybackMode(target);
        updateWindowMood(moodPanelController.activeMood());
        syncSourceUi();
    }

    private void syncSourceUi() {
        ambiance.activateSlot(liveSlot());
        liveAuraController.refresh();
    }

    @Override
    public TrackType sessionMood() { return modeShell.isListen() ? null : moodPanelController.activeMood(); }

    @Override
    public void playNow(File file, String title) {
        if (file == null || !file.isFile()) return;
        String label = DisplayNames.trackLabel(file, title);
        musicService.playOnDemand(file, label, () -> {
            ambiance.activateSlot(AuraSlot.ON_DEMAND);
            liveAuraController.refresh();
        });
    }

    public void openFiles(List<File> files) {
        fileOpener.open(files);
    }

    @Override
    public boolean pasteYoutubeLink() {
        return youTubeBarController.pasteFromClipboard();
    }

    @Override
    public void startPreview(File file) {
        musicService.previewTrack(file);
    }

    private void updateWindowMood(TrackType type) {
        if (mainRoot == null) return;
        mainRoot.setId(WindowAccent.rootId(sessionConfig.getAppMode(), musicService.getPlaybackMode(), type));
        if (sceneEditor != null) sceneEditor.refreshAccent();
    }

    public void setHostServices(HostServices hostServices) {
        this.hostServices = hostServices;
    }

    private void onLibraryDividerMoved(double position) {
        sessionConfig.setLibraryDividerPosition(position);
        saveDebounce.playFromStart();
    }

    @FXML
    private void onToggleLibrary() {
        libraryModes.toggle();
    }

    private void rememberListenLibrary(boolean collapsed) {
        sessionConfig.setLibraryCollapsed(collapsed);
        manager.save(sessionConfig);
    }

    @Override
    public void openSupportPage() {
        if (hostServices != null) hostServices.showDocument(CAFECITO_URL);
    }

    @Override
    public void applyActiveScene() {
        applyScene(sessionConfig.getActiveScene());
        if (sceneEditor != null) sceneEditor.refresh();
    }

    @Override
    public void openSceneEditor() {
        if (sceneEditor == null) {
            sceneEditor = SceneEditorController.create(mainRoot.getScene().getWindow(), this);
        }
        sceneEditor.show();
    }

    private void applyScene(Scene scene) {
        trackLoader.loadAssignments(scene);

        ambiance.applyScene(scene);

        refreshCards();
        moodPanelController.refreshButtonStates();
    }

    private void refreshMoodState() {
        refreshCards();
        moodPanelController.refreshButtonStates();
    }

    @Override public SessionConfig session() { return sessionConfig; }
    @Override public ObservableBooleanValue moodActionsVisible() { return modeShell.sessionActiveProperty(); }

    @Override public void playContext(String label, List<File> tracks, int start) { playlistPlayback.playContext(label, tracks, start); }
    @Override public MusicService musicService() { return musicService; }

    @Override public AmbianceCoordinator ambiance() { return ambiance; }

    @Override public String windowMoodId() { return mainRoot.getId(); }
    @Override public Window window() { return mainRoot.getScene().getWindow(); }
    @Override public void openMusicFolder() { libraryPanelController.openFolder(); }
    @Override public void showLibrary() { if (!libraryVisibility.isVisible()) onToggleLibrary(); }
    @Override public void showSession() { modeShell.showSession(); }
    @Override public void importPlaylists() { playlistPanelController.importFromDialog(); }
    @Override public void exportPlaylist() { playlistPanelController.exportToDialog(); }
    @Override public void importScenes() { sceneBarController.importFromDialog(); }
    @Override public void exportScene() { sceneBarController.exportActiveScene(); }
    @Override public void openAudioSettings() { audioSettingsController.open(); }
    @Override public PluginManager plugins() { return ambiance.plugins(); }

    @Override public void saveSession() { manager.save(sessionConfig); }

    @Override public boolean isFfmpegAvailable() { return ambiance.isFfmpegAvailable(); }

    @Override
    public void onSceneRenamed() {
        sceneBarController.refresh();
    }

    @Override
    public boolean deleteActiveScene() {
        if (!sessionConfig.deleteScene(sessionConfig.getActiveScene().getId())) return false;
        manager.save(sessionConfig);
        sceneBarController.refresh();
        applyActiveScene();
        return true;
    }

    @Override
    public void duplicateActiveScene(String name) {
        sceneBarController.duplicateActive(name);
    }

    @Override
    public void onAuraEdited(AuraSlot slot) {
        if (slot == null) return;
        ambiance.setAura(slot, sessionConfig.getActiveScene().getAura(slot));
        refreshCards();
        saveDebounce.playFromStart();
    }

    @Override
    public void assignTrack(TrackType type, File file) {
        trackLoader.assign(type, file, () -> {
            refreshCards();
            if (sceneEditor != null) sceneEditor.refreshTracks();
        });
    }

    @Override
    public void clearTrack(TrackType type) {
        if (type == null) return;
        trackLoader.clear(type);
        moodPanelController.refreshButtonStates();
        refreshCards();
        if (sceneEditor != null) sceneEditor.refreshTracks();
    }

    @Override
    public void applyBackground() {
        ambiance.applyBackgroundIfChanged(liveSlot());
    }

    @Override
    public void applyFitMode() {
        ambiance.applyFitMode();
    }

    private void refreshSceneEditorBackground() {
        if (sceneEditor != null) sceneEditor.refreshBackground();
    }

    public void setFfmpegAvailable(boolean available) {
        ambiance.setFfmpegAvailable(available);
    }

    @Override
    public void playPlaylistTrack(File file) {
        playlistPlayback.play(file);
    }

    @Override
    public Optional<String> promptNewPlaylistName() {
        return playlistPanelController.promptNewName();
    }

    @Override
    public void addToPlaylist(String playlistName, File source) {
        playlistPanelController.addLibraryItem(playlistName, source);
    }

    @Override
    public void playFolder(File folder) {
        if (folder != null && folder.isDirectory()) playFolders(List.of(folder));
    }

    @Override
    public void createPlaylistFromFolder(File folder) {
        playlistPanelController.createFromFolder(folder);
    }

    @Override
    public String selectedPlaylistName() {
        return playlistPanelController.selectedPlaylistName();
    }

    @Override
    public void showPendingPlaylistEntry(String text) {
        playlistPanelController.showPendingEntry(text);
    }

    @Override
    public void addPlaylistItem(String playlistName, PlaylistItem item) {
        playlistPanelController.addItem(playlistName, item);
    }

    @Override
    public void refreshPlaylistView() {
        playlistPanelController.refresh();
    }

    @Override
    public PlaylistManager playlistManager() {
        return playlistManager;
    }

    @Override
    public List<String> playlistNames() {
        return playlistManager.getPlaylists().stream().map(Playlist::getName).toList();
    }

    @Override
    public Optional<File> selectedLibraryItem() {
        return libraryPanelController.selectedItem();
    }

    @Override
    public void revealPlayingTrack() {
        playlistPanelController.revealPlaying();
    }

    @Override
    public NowPlayingModel nowPlaying() {
        return nowPlaying;
    }

    @Override
    public void persistPlaylists() {
        sessionConfig.setPlaylists(playlistManager.getPlaylists());
        manager.save(sessionConfig);
    }

    public void showWhatsNew() {
        Optional<UpdateChecker.Version> running = UpdateManager.get().currentVersion();
        if (running.isEmpty()) return;
        String lastSeen = sessionConfig.getLastSeenVersion();
        List<ReleaseNotes.Release> notes = ReleaseNotes.toShow(ReleaseNotes.bundled(), running, lastSeen);
        String current = running.get().toString();
        if (!current.equals(lastSeen)) {
            sessionConfig.setLastSeenVersion(current);
            manager.save(sessionConfig);
        }
        if (!notes.isEmpty()) WhatsNewDialog.show(window(), notes);
    }

    public void applySession(SessionConfig cfg) {
        if (cfg == null) return;
        sessionConfig.adoptScenesFrom(cfg);
        sessionConfig.adoptAmbianceIntroductionFrom(cfg);
        sessionConfig.adoptAudioCacheLimitFrom(cfg);
        sessionConfig.adoptExclusiveOutputFrom(cfg);
        sessionConfig.adoptSkippedUpdateVersionFrom(cfg);
        sessionConfig.adoptLastSeenVersionFrom(cfg);
        sessionConfig.adoptAppModeFrom(cfg);
        audioSettingsController.applySaved();

        String lastImgDir = cfg.getLastImageFolderPath();
        if (lastImgDir != null) {
            sessionConfig.setLastImageFolderPath(lastImgDir);
        }

        int screenIdx = cfg.getAmbianceScreenIndex();
        sessionConfig.setAmbianceScreenIndex(screenIdx);
        Platform.runLater(() -> ambianceToolbarController.restoreScreen(screenIdx));

        libraryPanelController.restoreFolder(cfg.getLastFolderPath(), cfg.getLibraryRoot());
        sessionConfig.setLibraryCollapsed(cfg.isLibraryCollapsed());
        sessionConfig.setMinimizeToTray(cfg.isMinimizeToTray());
        sessionConfig.setLibraryDividerPosition(cfg.getLibraryDividerPosition());
        libraryVisibility.setDividerPosition(cfg.getLibraryDividerPosition());
        libraryModes.restoreListen(cfg.isLibraryCollapsed());

        restoreRepeatModes(cfg);
        playlistManager.setPlaylists(cfg.getPlaylists());
        sessionConfig.setPlaylists(cfg.getPlaylists());
        sessionConfig.setActiveMode(cfg.getActiveMode());
        sessionConfig.setActivePlaylistName(cfg.getActivePlaylistName());
        playlistPanelController.refresh();

        if ("playlist".equalsIgnoreCase(cfg.getActiveMode())) {
            applyingSession = true;
            modeTabPane.getSelectionModel().select(playlistsTab);
            String savedPlaylist = cfg.getActivePlaylistName();
            if (savedPlaylist != null) {
                playlistManager.setActivePlaylist(savedPlaylist);
                playlistPanelController.selectPlaylist(savedPlaylist);
            }
            playlistPanelController.refresh();
            applyingSession = false;
        }
        modeShell.restore();
        sessionConfig.setLastListenTrack(cfg.getLastListenTrack(), cfg.getLastListenPlaylist());
        lastListenTrack.restore(cfg.getLastListenTrack(), cfg.getLastListenPlaylist());
        nowPlayingTracker.sync();

        Platform.runLater(() -> {
            nowPlayingBarController.restoreVolume(cfg.getMasterVolume());
            sceneBarController.refresh();
            applyScene(sessionConfig.getActiveScene());
        });
    }

    public void installTray(Stage stage) {
        mainMenuController.showMinimizeToTray();
        trayCleanup = TrayControls.install(this, stage, this::shutdownApp, mainMenuController.minimizeToTray());
    }

    @Override
    public void shutdownApp() {
        if (sceneEditor != null) sceneEditor.dispose();
        appShutdown.run();
    }

}
