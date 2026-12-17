package com.duhonha.dynamusic.bossbar;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LowHealthActionTest {

    @Test
    void clickingCyclesThroughEveryOption() {
        assertEquals(LowHealthAction.RAGED, LowHealthAction.NOTHING.next());
        assertEquals(LowHealthAction.RAGED_AND_PLAY, LowHealthAction.RAGED.next());
        assertEquals(LowHealthAction.NOTHING, LowHealthAction.RAGED_AND_PLAY.next());
    }

    @Test
    void onlyTheMusicOptionStartsPlayback() {
        assertFalse(LowHealthAction.NOTHING.switchesMood());
        assertTrue(LowHealthAction.RAGED.switchesMood());
        assertFalse(LowHealthAction.RAGED.startsPlaying());
        assertTrue(LowHealthAction.RAGED_AND_PLAY.startsPlaying());
    }

    @Test
    void unknownSettingFallsBackToRaged() {
        assertEquals(LowHealthAction.RAGED_AND_PLAY, LowHealthAction.parse("RAGED_AND_PLAY"));
        assertEquals(LowHealthAction.RAGED, LowHealthAction.parse("loud"));
        assertEquals(LowHealthAction.RAGED, LowHealthAction.parse(null));
    }

    @Test
    void labelShowsThreshold() {
        assertEquals("At 30%: Raged + music", LowHealthAction.RAGED_AND_PLAY.text());
    }
}
