package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraSlot;

import java.io.File;

final class ChangeAwareHost implements SceneHost {

    private final SceneHost delegate;
    private final Runnable onChanged;

    ChangeAwareHost(SceneHost delegate, Runnable onChanged) {
        this.delegate = delegate;
        this.onChanged = onChanged;
    }

    @Override public SessionConfig session() { return delegate.session(); }

    @Override public void saveSession() { delegate.saveSession(); }

    @Override public void onSceneRenamed() { delegate.onSceneRenamed(); }

    @Override public boolean deleteActiveScene() { return delegate.deleteActiveScene(); }

    @Override public void duplicateActiveScene(String name) { delegate.duplicateActiveScene(name); }

    @Override public void exportScene() { delegate.exportScene(); }

    @Override public void onAuraEdited(AuraSlot slot) { delegate.onAuraEdited(slot); }

    @Override public void assignTrack(TrackType type, File file) { delegate.assignTrack(type, file); }

    @Override public void clearTrack(TrackType type) { delegate.clearTrack(type); }

    @Override
    public void applyBackground() {
        delegate.applyBackground();
        onChanged.run();
    }

    @Override
    public void applyFitMode() {
        delegate.applyFitMode();
        onChanged.run();
    }

    @Override public boolean isFfmpegAvailable() { return delegate.isFfmpegAvailable(); }

    @Override public String windowMoodId() { return delegate.windowMoodId(); }
}
