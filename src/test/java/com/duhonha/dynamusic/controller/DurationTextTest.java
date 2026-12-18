package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class DurationTextTest {

    @Test
    void clockUnderAnHour() {
        assertEquals("3:05", DurationText.clock(185_000));
    }

    @Test
    void clockOverAnHour() {
        assertEquals("1:02:03", DurationText.clock(3_723_000));
    }

    @Test
    void totalWithHours() {
        assertEquals("11 h 20 min", DurationText.total((11 * 60 + 20) * 60_000L));
    }

    @Test
    void totalUnderAnHour() {
        assertEquals("45 min", DurationText.total(45 * 60_000L));
    }

    @Test
    void totalNeverZeroMinutes() {
        assertEquals("1 min", DurationText.total(20_000));
    }
}
