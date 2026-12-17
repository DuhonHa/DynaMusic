package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MiniPlayerShapeTest {

    @Test
    void eachPresetSizeKeepsItsOwnShape() {
        for (MiniPlayerShape shape : MiniPlayerShape.values()) {
            assertEquals(shape, MiniPlayerShape.of(shape.height()));
        }
    }

    @Test
    void aShortWindowIsAPill() {
        assertEquals(MiniPlayerShape.PILL, MiniPlayerShape.of(MiniPlayerShape.MIN_HEIGHT));
    }

    @Test
    void theToggleAlternatesBetweenBothShapes() {
        assertEquals(MiniPlayerShape.PILL, MiniPlayerShape.SQUARE.other());
        assertEquals(MiniPlayerShape.SQUARE, MiniPlayerShape.PILL.other());
    }

    @Test
    void thePillFitsAboveTheMinimumSize() {
        assertTrue(MiniPlayerShape.PILL.height() >= MiniPlayerShape.MIN_HEIGHT);
        assertTrue(MiniPlayerShape.PILL.width() >= MiniPlayerShape.MIN_WIDTH);
    }
}
