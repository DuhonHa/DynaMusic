package com.duhonha.dynamusic.phoneremote;

import com.duhonha.dynamusic.plugin.api.Mood;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandTest {

    @Test
    void parsesTransportActions() {
        assertEquals(Command.Action.TOGGLE, Command.parse("toggle", null).orElseThrow().action());
        assertEquals(Command.Action.NEXT, Command.parse("NEXT", null).orElseThrow().action());
        assertEquals(Command.Action.PREVIOUS, Command.parse("previous", "x").orElseThrow().action());
    }

    @Test
    void clampsVolumeAndRejectsJunk() {
        assertEquals(1.0, Command.parse("volume", "3").orElseThrow().volume());
        assertEquals(0.0, Command.parse("volume", "-1").orElseThrow().volume());
        assertEquals(0.4, Command.parse("volume", "0.4").orElseThrow().volume());
        assertTrue(Command.parse("volume", "loud").isEmpty());
        assertTrue(Command.parse("volume", "NaN").isEmpty());
        assertTrue(Command.parse("volume", null).isEmpty());
    }

    @Test
    void parsesMoodsCaseInsensitively() {
        assertEquals(Mood.RAGED, Command.parse("mood", "raged").orElseThrow().mood());
        assertTrue(Command.parse("mood", "angry").isEmpty());
        assertTrue(Command.parse("mood", null).isEmpty());
    }

    @Test
    void unknownActionIsEmpty() {
        assertTrue(Command.parse("shutdown", null).isEmpty());
        assertTrue(Command.parse(null, null).isEmpty());
    }
}
