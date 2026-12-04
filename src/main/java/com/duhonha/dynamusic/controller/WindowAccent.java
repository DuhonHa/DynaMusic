package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AppMode;
import com.duhonha.dynamusic.service.MusicService.PlaybackMode;

final class WindowAccent {

    private WindowAccent() {
    }

    static String rootId(AppMode appMode, PlaybackMode mode, TrackType mood) {
        if (appMode != AppMode.SESSION || mode != PlaybackMode.MOOD || mood == null) return null;
        return switch (mood) {
            case PAUSED -> "window-paused";
            case RAGED -> "window-raged";
            case NORMAL -> "window-normal";
            case ADVANTAGE -> "window-advantage";
        };
    }
}
