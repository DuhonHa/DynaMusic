package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LayoutWidthTest {

    @Test
    void halfOfA1366ScreenIsNarrow() {
        assertEquals(LayoutWidth.NARROW, LayoutWidth.of(683));
    }

    @Test
    void halfOfA1920ScreenIsMedium() {
        assertEquals(LayoutWidth.MEDIUM, LayoutWidth.of(960));
    }

    @Test
    void fullHdIsWide() {
        assertEquals(LayoutWidth.WIDE, LayoutWidth.of(1920));
    }

    @Test
    void thresholdsBelongToTheWiderLayout() {
        assertEquals(LayoutWidth.MEDIUM, LayoutWidth.of(LayoutWidth.NARROW_BELOW));
        assertEquals(LayoutWidth.WIDE, LayoutWidth.of(LayoutWidth.MEDIUM_BELOW));
    }
}
