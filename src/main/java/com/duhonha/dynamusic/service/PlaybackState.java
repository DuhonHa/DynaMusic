package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.enums.TrackType;

import java.util.Optional;

public record PlaybackState(
        MusicService.PlaybackMode mode,
        boolean previewSoundedLast,
        TrackType moodType,
        SoundingTrack preview,
        SoundingTrack mood,
        SoundingTrack playlist,
        SoundingTrack onDemand,
        Optional<PendingLoad> pending) {

    public PlaybackState(MusicService.PlaybackMode mode, boolean previewSoundedLast, TrackType moodType,
                         SoundingTrack preview, SoundingTrack mood, SoundingTrack playlist,
                         SoundingTrack onDemand) {
        this(mode, previewSoundedLast, moodType, preview, mood, playlist, onDemand, Optional.empty());
    }
}
