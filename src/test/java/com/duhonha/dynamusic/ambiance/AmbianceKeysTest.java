package com.duhonha.dynamusic.ambiance;

import javafx.scene.input.KeyCode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AmbianceKeysTest {

    private final List<String> events = new ArrayList<>();
    private final AmbianceKeys keys = new AmbianceKeys();

    AmbianceKeysTest() {
        keys.setOnMood(number -> events.add("mood" + number));
        keys.setOnTogglePlayback(() -> events.add("play"));
        keys.setOnToggleFullscreen(() -> events.add("fullscreen"));
        keys.setOnExitFullscreen(() -> events.add("exit"));
    }

    @Test
    void digitsAndNumpadMapToMoodNumbers() {
        assertEquals(1, AmbianceKeys.moodNumber(KeyCode.DIGIT1));
        assertEquals(4, AmbianceKeys.moodNumber(KeyCode.NUMPAD4));
        assertEquals(0, AmbianceKeys.moodNumber(KeyCode.DIGIT5));
    }

    @Test
    void handledKeysDispatch() {
        assertTrue(keys.pressed(KeyCode.NUMPAD3));
        assertTrue(keys.pressed(KeyCode.SPACE));
        assertTrue(keys.pressed(KeyCode.F11));
        assertTrue(keys.pressed(KeyCode.ESCAPE));
        assertEquals(List.of("mood3", "play", "fullscreen", "exit"), events);
    }

    @Test
    void unrelatedKeysAreNotHandled() {
        assertFalse(keys.pressed(KeyCode.A));
        assertTrue(events.isEmpty());
    }

    @Test
    void heldKeyIsIgnoredUntilReleased() {
        keys.pressed(KeyCode.SPACE);
        assertTrue(keys.pressed(KeyCode.SPACE));
        keys.released(KeyCode.SPACE);
        keys.pressed(KeyCode.SPACE);
        assertEquals(List.of("play", "play"), events);
    }

    @Test
    void resetAllowsHeldKeyAgain() {
        keys.pressed(KeyCode.DIGIT2);
        keys.reset();
        keys.pressed(KeyCode.DIGIT2);
        assertEquals(List.of("mood2", "mood2"), events);
    }
}
