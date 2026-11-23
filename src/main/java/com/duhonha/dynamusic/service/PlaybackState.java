package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.enums.TrackType;

public record PlaybackState(
        MusicService.PlaybackMode mode,
        boolean previewSoundedLast,
        TrackType moodType,
        SoundingTrack preview,
        SoundingTrack mood,
        SoundingTrack playlist,
        SoundingTrack onDemand) {
}
