package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingModel;
import com.duhonha.dynamusic.model.NowPlayingSource;
import com.duhonha.dynamusic.service.PendingLoad;
import com.duhonha.dynamusic.service.PlaybackState;
import com.duhonha.dynamusic.service.SoundingTrack;

import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

final class NowPlayingTracker {

    private final Supplier<PlaybackState> playbackState;
    private final Supplier<String> activePlaylistName;
    private final NowPlayingModel model;
    private final BooleanSupplier listening;
    private final Supplier<Optional<NowPlaying>> restored;

    NowPlayingTracker(Supplier<PlaybackState> playbackState, Supplier<String> activePlaylistName,
                      NowPlayingModel model, BooleanSupplier listening, Supplier<Optional<NowPlaying>> restored) {
        this.playbackState = playbackState;
        this.activePlaylistName = activePlaylistName;
        this.model = model;
        this.listening = listening;
        this.restored = restored;
    }

    void sync() {
        NowPlaying decided = decide(playbackState.get(), activePlaylistName.get());
        model.show(forListen(decided, listening.getAsBoolean(), restored.get()));
    }

    static NowPlaying forListen(NowPlaying decided, boolean listening, Optional<NowPlaying> restored) {
        if (!listening) return decided;
        if (decided.source() != NowPlayingSource.MOOD && decided.source() != NowPlayingSource.NONE) return decided;
        return restored.orElse(NowPlaying.NONE);
    }

    static NowPlaying decide(PlaybackState state, String playlistName) {
        if (state.pending().isPresent()) return pendingOf(state.pending().get(), playlistName);
        if (state.previewSoundedLast()) {
            return of(NowPlayingSource.PREVIEW, "", state.preview());
        }
        return switch (state.mode()) {
            case MOOD -> of(NowPlayingSource.MOOD, state.moodType() == null ? "" : state.moodType().name(),
                    state.mood());
            case PLAYLIST -> of(NowPlayingSource.PLAYLIST, playlistName, state.playlist());
            case ON_DEMAND -> of(NowPlayingSource.ON_DEMAND, "", state.onDemand());
        };
    }

    private static NowPlaying pendingOf(PendingLoad load, String playlistName) {
        String sourceName = switch (load.source()) {
            case MOOD -> load.moodType() == null ? "" : load.moodType().name();
            case PLAYLIST -> playlistName;
            default -> "";
        };
        SoundingTrack track = load.track();
        return new NowPlaying(load.source(), sourceName, track.title(), track.detail(), track.file(), false,
                track.state());
    }

    private static NowPlaying of(NowPlayingSource source, String sourceName, SoundingTrack track) {
        if (!track.isPresent()) return NowPlaying.NONE;
        return new NowPlaying(source, sourceName, track.title(), track.detail(), track.file(), track.playing());
    }
}
