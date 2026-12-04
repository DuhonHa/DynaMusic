package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.NowPlayingSource;

public record PendingLoad(NowPlayingSource source, TrackType moodType, SoundingTrack track) {
}
