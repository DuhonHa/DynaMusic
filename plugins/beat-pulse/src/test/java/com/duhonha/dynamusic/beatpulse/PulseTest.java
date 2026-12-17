package com.duhonha.dynamusic.beatpulse;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PulseTest {

    @Test
    void risesAtOnceAndFallsSlowly() {
        Pulse pulse = new Pulse();
        pulse.feed(0.8, 0, 0);
        assertEquals(0.8, pulse.level(), 1e-9);
        pulse.feed(0, 0, 0);
        assertTrue(pulse.level() > 0.6 && pulse.level() < 0.8);
    }

    @Test
    void flashesWhenTheBeatCountChanges() {
        Pulse pulse = new Pulse();
        pulse.feed(0, 5, 0.5);
        assertEquals(0, pulse.flash(), 1e-9);
        pulse.feed(0, 6, 0.5);
        assertEquals(0.9, pulse.flash(), 1e-9);
        pulse.feed(0, 6, 0.5);
        assertTrue(pulse.flash() < 0.9);
    }

    @Test
    void ignoresBrokenNumbers() {
        Pulse pulse = new Pulse();
        pulse.feed(Double.NaN, 0, Double.POSITIVE_INFINITY);
        assertEquals(0, pulse.level(), 1e-9);
    }
}
