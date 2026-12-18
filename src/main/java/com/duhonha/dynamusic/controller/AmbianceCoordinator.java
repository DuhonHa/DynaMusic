package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.ambiance.AmbianceStage;
import com.duhonha.dynamusic.ambiance.BackgroundFitMode;
import com.duhonha.dynamusic.ambiance.BoomerangBaker;
import com.duhonha.dynamusic.ambiance.TransitionStyle;
import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundConfig;
import com.duhonha.dynamusic.model.BackgroundResolver;
import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.Scene;
import com.duhonha.dynamusic.plugin.PluginManager;
import com.duhonha.dynamusic.plugin.api.AudioLevels;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.service.AudioFeatures;
import javafx.application.Platform;
import javafx.scene.image.Image;
import javafx.scene.image.WritableImage;
import javafx.scene.layout.Pane;
import javafx.stage.Screen;
import javafx.util.Duration;

import java.io.File;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

public final class AmbianceCoordinator {

    private static final TrackType[] MOOD_KEYS = {
        TrackType.PAUSED, TrackType.NORMAL, TrackType.RAGED, TrackType.ADVANTAGE
    };

    private final AmbianceStage stage = new AmbianceStage();
    private final BoomerangBaker boomerangBaker = new BoomerangBaker();
    private final SessionConfig session;
    private final Runnable saveSession;
    private final Supplier<AuraSlot> liveSlot;

    private final PluginManager plugins = new PluginManager(new PluginHost());
    private BiConsumer<TrackType, Boolean> moodRequester = (type, play) -> { };
    private Predicate<TrackType> moodGate = type -> false;
    private Mood lastMood = Mood.NORMAL;
    private Supplier<AudioFeatures> audioSource = () -> AudioFeatures.SILENT;

    private boolean ffmpegAvailable = false;
    private BackgroundConfig appliedBackground;
    private String bakeGuardSrc;
    private long bakeGuardStart;
    private long bakeGuardEnd;

    public AmbianceCoordinator(SessionConfig session, Runnable saveSession, Supplier<AuraSlot> liveSlot,
                               Runnable onBackgroundDropped) {
        this.session = session;
        this.saveSession = saveSession;
        this.liveSlot = liveSlot;
        stage.setOnBackgroundDropped(path -> {
            applyDroppedBackground(path);
            Platform.runLater(onBackgroundDropped);
        });
        stage.setOnMoodKey(number -> requestMood(MOOD_KEYS[number - 1], true));
    }

    public void open() {
        stage.open();
    }

    public void show() {
        stage.show();
    }

    public void hide() {
        stage.hide();
    }

    public boolean isVisible() {
        return stage.isVisible();
    }

    public void setOnVisibilityChanged(Consumer<Boolean> callback) {
        stage.setOnVisibilityChanged(callback);
    }

    public void applyScreen(int index) {
        stage.applyScreen(index);
    }

    public boolean isFullscreen() {
        return stage.isFullscreen();
    }

    public void setFullscreen(boolean on) {
        stage.setFullscreen(on);
    }

    public void setOnFullscreenChanged(Consumer<Boolean> callback) {
        stage.setOnFullscreenChanged(callback);
    }

    public int screenNumber() {
        return stage.screenNumber();
    }

    public WritableImage snapshot(double targetWidth) {
        return stage.snapshot(targetWidth);
    }

    public void setOnTogglePlayback(Runnable handler) {
        stage.setOnTogglePlayback(handler == null ? () -> { } : handler);
    }

    public boolean requestMood(TrackType type, boolean startPlaying) {
        if (type == null || !moodGate.test(type)) return false;
        moodRequester.accept(type, startPlaying);
        return true;
    }

    public void setAudioSource(Supplier<AudioFeatures> source) {
        audioSource = source == null ? () -> AudioFeatures.SILENT : source;
        stage.setAudioSource(source);
    }

    public void setAura(AuraSlot slot, AuraConfig aura) {
        stage.setAura(slot, aura);
    }

    public boolean isFfmpegAvailable() {
        return ffmpegAvailable;
    }

    public void setFfmpegAvailable(boolean available) {
        this.ffmpegAvailable = available;
    }

    public void applyScene(Scene scene) {
        Map<AuraSlot, AuraConfig> auras = new EnumMap<>(AuraSlot.class);
        for (AuraSlot slot : AuraSlot.values()) auras.put(slot, scene.getAura(slot));
        stage.setAuras(auras);
        trackMood(liveSlot.get());
        stage.setActiveSlot(liveSlot.get());
        showLiveBackground();
    }

    public PluginManager plugins() {
        return plugins;
    }

    public void setMoodRequester(BiConsumer<TrackType, Boolean> requester) {
        this.moodRequester = requester == null ? (type, play) -> { } : requester;
    }

    public void setMoodGate(Predicate<TrackType> gate) {
        this.moodGate = gate == null ? type -> false : gate;
    }

    public void startPlugins() {
        plugins.startEnabled();
    }

    private Mood currentMood() {
        Mood live = moodOf(liveSlot.get());
        return live != null ? live : lastMood;
    }

    private void trackMood(AuraSlot slot) {
        Mood mood = moodOf(slot);
        if (mood == null || mood == lastMood) return;
        lastMood = mood;
        plugins.moodChanged(mood);
    }

    private static Mood moodOf(AuraSlot slot) {
        if (slot == null || slot == AuraSlot.ON_DEMAND) return null;
        return Mood.valueOf(slot.name());
    }

    private final class PluginHost implements PluginManager.Host {
        @Override
        public Mood currentMood() {
            return AmbianceCoordinator.this.currentMood();
        }

        @Override
        public boolean requestMood(Mood mood, boolean startPlaying) {
            return AmbianceCoordinator.this.requestMood(TrackType.valueOf(mood.name()), startPlaying);
        }

        @Override
        public void attachOverlay(Pane overlay) {
            stage.addPluginOverlay(overlay);
        }

        @Override
        public void detachOverlay(Pane overlay) {
            stage.removePluginOverlay(overlay);
        }

        @Override
        public void attachBackground(Pane background) {
            stage.addPluginBackground(background);
        }

        @Override
        public void detachBackground(Pane background) {
            stage.removePluginBackground(background);
        }

        @Override
        public boolean isAmbianceVisible() {
            return stage.isVisible();
        }

        @Override
        public void showAmbiance() {
            stage.show();
        }

        @Override
        public void hideAmbiance() {
            stage.hide();
        }

        @Override
        public int screenCount() {
            return Screen.getScreens().size();
        }

        @Override
        public void moveAmbianceToScreen(int index) {
            if (index >= 0 && index < screenCount()) stage.applyScreen(index);
        }

        @Override
        public Image snapshotAmbiance() {
            return stage.snapshot();
        }

        @Override
        public AudioLevels audioLevels() {
            AudioFeatures f = audioSource.get();
            if (f == null) return AudioLevels.SILENT;
            return new AudioLevels(f.bass(), f.mid(), f.high(), f.energy(), f.beatCount(), f.beatStrength());
        }
    }

    public void activateSlot(AuraSlot slot) {
        stage.setActiveSlot(slot);
        trackMood(slot);
        applyBackgroundIfChanged(slot);
    }

    public void applyBackgroundIfChanged(AuraSlot slot) {
        BackgroundConfig next = resolveBackground(slot);
        if (BackgroundResolver.needsShow(appliedBackground, next)) {
            showBackground(next, stage.activeTransitionStyle());
        }
    }

    public void applyFitMode() {
        BackgroundConfig live = resolveBackground(liveSlot.get());
        stage.setBackgroundFitMode(BackgroundFitMode.fromString(live.getFitMode()));
        if (appliedBackground != null) appliedBackground.setFitMode(live.getFitMode());
    }

    private void applyDroppedBackground(String path) {
        BackgroundConfig bg = currentBackground();
        bg.setPath(path);
        session.setLastImageFolderPath(new File(path).getParent());
        bg.setSegmentStartMs(null);
        bg.setSegmentEndMs(null);
        bg.setBoomerangEnabled(false);
        appliedBackground = bg.copy();
        saveSession.run();
    }

    private BackgroundConfig currentBackground() {
        return session.getActiveScene().backgroundFor(liveSlot.get());
    }

    private void showLiveBackground() {
        showBackground(resolveBackground(liveSlot.get()), TransitionStyle.NEUTRAL);
    }

    private BackgroundConfig resolveBackground(AuraSlot slot) {
        return BackgroundResolver.resolve(session.getActiveScene(), slot, this::isUsableMedia, ffmpegAvailable);
    }

    private boolean isUsableMedia(String path) {
        return !boomerangBaker.isCachePath(path) && new File(path).exists();
    }

    private void showBackground(BackgroundConfig bg, TransitionStyle style) {
        String bgPath = bg.getPath();
        Long segStart = bg.getSegmentStartMs();
        Long segEnd = bg.getSegmentEndMs();
        Double storedRate = bg.getPlaybackRate();
        double rate = storedRate != null ? storedRate : 1.0;
        BackgroundFitMode fit = BackgroundFitMode.fromString(bg.getFitMode());

        stage.resetBoomerang();
        appliedBackground = bg;

        if (bgPath == null) {
            stage.setBackground(null, style);
            stage.clearVideoSegment();
            stage.setBackgroundFitMode(fit);
            return;
        }

        stage.setBackground(bgPath, style);
        boolean isVideo = "Video".equals(BackgroundEditorController.mediaType(bgPath));
        if (isVideo && segStart != null && segEnd != null) {
            stage.setVideoSegment(Duration.millis(segStart), Duration.millis(segEnd));
        } else {
            stage.clearVideoSegment();
        }
        stage.setVideoRate(rate);
        stage.setBackgroundFitMode(fit);

        if (isVideo && Boolean.TRUE.equals(bg.getBoomerangEnabled())) {
            if (boomerangBaker.isCached(bgPath, segStart, segEnd)) {
                stage.activateBoomerang(boomerangBaker.cacheKeyPath(bgPath, segStart, segEnd).toString());
            } else {
                startBake(bgPath, segStart, segEnd);
            }
        }
    }

    private void startBake(String src, long start, long end) {
        bakeGuardSrc = src;
        bakeGuardStart = start;
        bakeGuardEnd = end;
        boomerangBaker.bakeAsync(src, start, end,
                outPath -> Platform.runLater(() -> onBakeSuccess(outPath, src, start, end)),
                err -> Platform.runLater(() -> onBakeFailure(err, src, start, end)));
    }

    private boolean isBakeStillWanted(String src, long start, long end) {
        BackgroundConfig bg = appliedBackground;
        return bg != null
                && src.equals(bg.getPath())
                && bg.getSegmentStartMs() != null
                && start == bg.getSegmentStartMs()
                && bg.getSegmentEndMs() != null
                && end == bg.getSegmentEndMs()
                && src.equals(bakeGuardSrc)
                && start == bakeGuardStart
                && end == bakeGuardEnd;
    }

    private void onBakeSuccess(Path out, String src, long start, long end) {
        if (!isBakeStillWanted(src, start, end)) return;
        stage.activateBoomerang(out.toString());
    }

    private void onBakeFailure(String stderrTail, String src, long start, long end) {
        System.err.println(stderrTail);
        if (!isBakeStillWanted(src, start, end)) return;
        stage.deactivateBoomerang();
        appliedBackground.setBoomerangEnabled(false);
        BackgroundConfig persisted = currentBackground();
        if (src.equals(persisted.getPath())) persisted.setBoomerangEnabled(false);
        saveSession.run();
    }
}
