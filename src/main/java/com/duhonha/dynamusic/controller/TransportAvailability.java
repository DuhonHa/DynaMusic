package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlayingSource;

record TransportAvailability(boolean shuffle, boolean previous, boolean next, boolean repeat) {

    static TransportAvailability of(NowPlayingSource source) {
        boolean playlist = source == NowPlayingSource.PLAYLIST;
        return new TransportAvailability(playlist, playlist, playlist, source != NowPlayingSource.NONE);
    }
}
