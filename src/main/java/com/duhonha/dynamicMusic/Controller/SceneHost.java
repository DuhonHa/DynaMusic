package com.duhonha.dynamicMusic.Controller;

import com.duhonha.dynamicMusic.Enums.TrackType;
import com.duhonha.dynamicMusic.config.SessionConfig;
import com.duhonha.dynamicMusic.model.AuraSlot;

import java.io.File;

public interface SceneHost {

    SessionConfig session();

    void saveSession();

    void onSceneRenamed();

    boolean deleteActiveScene();

    void onAuraEdited(AuraSlot slot);

    void assignTrack(TrackType type, File file);

    void clearTrack(TrackType type);

    void applyBackground();

    void applyFitMode();

    boolean isFfmpegAvailable();
}
