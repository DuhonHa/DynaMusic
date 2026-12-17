package com.duhonha.dynamusic.bossbar;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BossHealthTest {

    @Test
    void clampsToBounds() {
        BossHealth health = new BossHealth(100, 150);
        assertEquals(100, health.current());
        health.set(-5);
        assertEquals(0, health.current());
        assertTrue(health.isDefeated());
        health.adjust(500);
        assertEquals(100, health.current());
    }

    @Test
    void maxIsAtLeastOneAndClampsCurrent() {
        BossHealth health = new BossHealth(100, 80);
        health.setMax(50);
        assertEquals(50, health.current());
        health.setMax(0);
        assertEquals(1, health.max());
        assertEquals(1, health.current());
    }

    @Test
    void lowThresholdIsThirtyPercentInclusive() {
        BossHealth health = new BossHealth(100, 31);
        assertFalse(health.isLow());
        health.set(30);
        assertTrue(health.isLow());
    }

    @Test
    void crossingTriggersOncePerCrossing() {
        BossHealth health = new BossHealth(100, 40);
        assertFalse(health.adjust(-5));
        assertTrue(health.adjust(-5));
        assertFalse(health.adjust(-1));
        assertFalse(health.adjust(-1));
        assertFalse(health.set(0));
        assertFalse(health.adjust(5));
        assertFalse(health.set(100));
        assertTrue(health.set(30));
    }

    @Test
    void startingLowDoesNotTrigger() {
        BossHealth health = new BossHealth(100, 10);
        assertFalse(health.adjust(-1));
    }

    @Test
    void raisingMaxCanReenterNothingButLoweringMaxCanCross() {
        BossHealth health = new BossHealth(100, 50);
        assertFalse(health.setMax(160));
        assertFalse(health.setMax(160));
        BossHealth other = new BossHealth(100, 50);
        assertTrue(other.setMax(500));
    }

    @Test
    void rearmAllowsRetryOnNextChange() {
        BossHealth health = new BossHealth(100, 40);
        assertTrue(health.set(30));
        health.rearm();
        assertTrue(health.adjust(-1));
        assertFalse(health.adjust(-1));
    }
}
