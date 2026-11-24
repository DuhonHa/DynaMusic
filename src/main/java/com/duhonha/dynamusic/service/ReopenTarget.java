package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.model.NowPlayingSource;

enum ReopenTarget {
    PREVIEW,
    PLAYLIST,
    ON_DEMAND,
    NONE;

    static ReopenTarget of(NowPlayingSource source) {
        return switch (source) {
            case PREVIEW -> PREVIEW;
            case PLAYLIST -> PLAYLIST;
            case ON_DEMAND -> ON_DEMAND;
            case MOOD, NONE -> NONE;
        };
    }
}
