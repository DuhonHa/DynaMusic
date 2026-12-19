package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingSource;

import java.util.Locale;
import java.util.Optional;

record MoodNowPlaying(String title, String detail, String styleClass) {

    static final String STYLE_PREFIX = "mood-strip-";
    private static final String SEPARATOR = " · ";

    static Optional<MoodNowPlaying> of(NowPlaying current, String sceneName) {
        if (current.source() != NowPlayingSource.MOOD) return Optional.empty();
        String mood = current.sourceName().toLowerCase(Locale.ROOT);
        if (mood.isEmpty()) return Optional.of(new MoodNowPlaying(sceneName, current.title(), ""));
        String label = Character.toUpperCase(mood.charAt(0)) + mood.substring(1);
        return Optional.of(new MoodNowPlaying(sceneName + SEPARATOR + label, current.title(), STYLE_PREFIX + mood));
    }
}
