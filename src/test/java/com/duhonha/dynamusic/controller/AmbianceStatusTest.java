package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AmbianceStatusTest {

    @Test
    void hiddenIgnoresPlacement() {
        assertEquals("Hidden", AmbianceStatus.subtitle(false, 2, true));
    }

    @Test
    void showingWindowNamesScreen() {
        assertEquals("Screen 1 · Window", AmbianceStatus.subtitle(true, 1, false));
    }

    @Test
    void showingFullscreenNamesScreen() {
        assertEquals("Screen 2 · Fullscreen", AmbianceStatus.subtitle(true, 2, true));
    }

    @Test
    void unknownScreenOmitsNumber() {
        assertEquals("Screen · Window", AmbianceStatus.subtitle(true, 0, false));
    }
}
