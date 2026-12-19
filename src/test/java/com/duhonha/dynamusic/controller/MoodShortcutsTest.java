package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AppMode;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoodShortcutsTest {

    @Test
    void moodKeysWorkInSessionMode() {
        assertTrue(MoodShortcuts.enabled(AppMode.SESSION));
    }

    @Test
    void moodKeysDoNothingInListenMode() {
        assertFalse(MoodShortcuts.enabled(AppMode.LISTEN));
    }
}
