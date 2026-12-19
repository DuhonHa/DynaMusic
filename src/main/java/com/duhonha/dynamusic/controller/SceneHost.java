package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.model.AuraSlot;

import java.io.File;

public interface SceneHost {

    SessionConfig session();

    void saveSession();

    void onSceneRenamed();

    boolean deleteActiveScene();

    void duplicateActiveScene(String name);

    void exportScene();

    void onAuraEdited(AuraSlot slot);

    void assignTrack(TrackType type, File file);

    void clearTrack(TrackType type);

    void applyBackground();

    void applyFitMode();

    boolean isFfmpegAvailable();

    String windowMoodId();
}
