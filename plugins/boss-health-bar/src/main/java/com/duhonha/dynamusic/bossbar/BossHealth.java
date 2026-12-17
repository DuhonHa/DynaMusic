package com.duhonha.dynamusic.bossbar;

final class BossHealth {

    static final int DEFAULT_MAX = 100;
    static final int LOW_PERCENT = 30;

    private int max;
    private int current;
    private boolean low;

    BossHealth(int max, int current) {
        this.max = Math.max(1, max);
        this.current = clamp(current);
        this.low = isLow();
    }

    int max() {
        return max;
    }

    int current() {
        return current;
    }

    double fraction() {
        return (double) current / max;
    }

    boolean isDefeated() {
        return current == 0;
    }

    boolean isLow() {
        return current * 100L <= (long) max * LOW_PERCENT;
    }

    boolean adjust(int delta) {
        return set(current + delta);
    }

    boolean set(int value) {
        current = clamp(value);
        return crossedIntoLow();
    }

    boolean setMax(int value) {
        max = Math.max(1, value);
        current = clamp(current);
        return crossedIntoLow();
    }

    void rearm() {
        low = false;
    }

    private boolean crossedIntoLow() {
        boolean now = isLow();
        boolean crossed = now && !low;
        low = now;
        return crossed;
    }

    private int clamp(int value) {
        return Math.max(0, Math.min(max, value));
    }
}
