package com.duhonha.dynamusic.beatpulse;

final class Pulse {

    static final double DECAY = 0.88;

    private double level;
    private double flash;
    private long lastBeat = -1;

    void feed(double bass, long beatCount, double beatStrength) {
        double target = clamp(bass);
        level = target > level ? target : level * DECAY + target * (1 - DECAY);
        if (lastBeat >= 0 && beatCount != lastBeat) flash = Math.max(flash, clamp(0.4 + beatStrength));
        else flash *= DECAY;
        lastBeat = beatCount;
    }

    double level() {
        return level;
    }

    double flash() {
        return flash;
    }

    private static double clamp(double v) {
        return Double.isFinite(v) ? Math.max(0, Math.min(1, v)) : 0;
    }
}
