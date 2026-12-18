package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingSource;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoodNowPlayingTest {

    @Test
    void aMoodShowsSceneAndMoodOnTheTitleLineAndTheTrackOnTheDetailLine() {
        NowPlaying now = new NowPlaying(NowPlayingSource.MOOD, "RAGED", "Boss theme", "Artist", true);
        MoodNowPlaying mood = MoodNowPlaying.of(now, "Dragon's lair").orElseThrow();
        assertEquals("Dragon's lair · Raged", mood.title());
        assertEquals("Boss theme", mood.detail());
        assertEquals("mood-strip-raged", mood.styleClass());
    }

    @Test
    void aMoodWithoutANameShowsOnlyTheScene() {
        NowPlaying now = new NowPlaying(NowPlayingSource.MOOD, "", "Boss theme", "", true);
        MoodNowPlaying mood = MoodNowPlaying.of(now, "Dragon's lair").orElseThrow();
        assertEquals("Dragon's lair", mood.title());
        assertEquals("", mood.styleClass());
    }

    @Test
    void otherSourcesAreLeftAlone() {
        NowPlaying now = new NowPlaying(NowPlayingSource.PLAYLIST, "Mix", "Song", "Artist", true);
        assertTrue(MoodNowPlaying.of(now, "Scene").isEmpty());
        assertTrue(MoodNowPlaying.of(NowPlaying.NONE, "Scene").isEmpty());
    }
}
