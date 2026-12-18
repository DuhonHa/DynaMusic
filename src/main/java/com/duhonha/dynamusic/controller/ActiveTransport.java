package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.service.MusicService;

import java.util.function.BooleanSupplier;

final class ActiveTransport {

    private final MusicService musicService;
    private final Runnable startPlaylist;
    private final BooleanSupplier moodAllowed;
    private final Runnable enterMood;

    ActiveTransport(MusicService musicService, Runnable startPlaylist, BooleanSupplier moodAllowed,
                    Runnable enterMood) {
        this.musicService = musicService;
        this.startPlaylist = startPlaylist;
        this.moodAllowed = moodAllowed;
        this.enterMood = enterMood;
    }

    void togglePlayPause() {
        if (shouldTakeOverWithMood()) {
            enterMood.run();
            musicService.fadeInAndPlay();
            return;
        }
        switch (musicService.activeSource()) {
            case PREVIEW -> togglePreview();
            case MOOD -> toggleMood();
            case PLAYLIST -> togglePlaylist();
            case ON_DEMAND -> toggleOnDemand();
            default -> { }
        }
    }

    void resumeMood(boolean startPlaying) {
        if (startPlaying && !musicService.isPlaying()) musicService.fadeInAndPlay();
    }

    private boolean shouldTakeOverWithMood() {
        TrackType mood = musicService.getCurrentTrack();
        return moodAllowed.getAsBoolean()
                && musicService.activeSource() == NowPlayingSource.PLAYLIST
                && !musicService.isPlaylistPlaying()
                && mood != null && musicService.isLoaded(mood);
    }

    void seek(double fraction) {
        switch (musicService.activeSource()) {
            case PREVIEW -> musicService.seekPreview(fraction);
            case MOOD -> seekMood(fraction);
            case PLAYLIST -> musicService.seekPlaylist(fraction);
            case ON_DEMAND -> musicService.seekOnDemand(fraction);
            default -> { }
        }
    }

    private void togglePreview() {
        if (musicService.isPreviewPlaying()) musicService.previewPause();
        else musicService.previewPlay();
    }

    private void seekMood(double fraction) {
        if (moodAllowed.getAsBoolean()) musicService.seekCurrentTrack(fraction);
    }

    private void toggleMood() {
        if (!moodAllowed.getAsBoolean()) return;
        if (musicService.isPlaying()) musicService.fadeOutAndPause(null);
        else musicService.fadeInAndPlay();
    }

    private void togglePlaylist() {
        if (musicService.isPlaylistPlaying()) musicService.playlistPause();
        else if (musicService.hasPlaylistTrack()) musicService.playlistPlay();
        else startPlaylist.run();
    }

    private void toggleOnDemand() {
        if (musicService.isOnDemandPlaying()) musicService.onDemandPause();
        else musicService.onDemandPlay();
    }
}
