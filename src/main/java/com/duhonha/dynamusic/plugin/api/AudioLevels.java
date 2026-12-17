package com.duhonha.dynamusic.plugin.api;

public record AudioLevels(double bass, double mid, double high, double energy, long beatCount, double beatStrength) {

    public static final AudioLevels SILENT = new AudioLevels(0, 0, 0, 0, 0, 0);
}
