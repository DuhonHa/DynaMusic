package com.duhonha.dynamusic.controller;

final class DurationText {

    private static final long MILLIS_PER_SECOND = 1000;
    private static final long SECONDS_PER_MINUTE = 60;
    private static final long SECONDS_PER_HOUR = 3600;

    private DurationText() {
    }

    static String clock(long millis) {
        long seconds = Math.max(millis, 0) / MILLIS_PER_SECOND;
        long hours = seconds / SECONDS_PER_HOUR;
        long minutes = seconds % SECONDS_PER_HOUR / SECONDS_PER_MINUTE;
        long rest = seconds % SECONDS_PER_MINUTE;
        if (hours > 0) return String.format("%d:%02d:%02d", hours, minutes, rest);
        return String.format("%d:%02d", minutes, rest);
    }

    static String total(long millis) {
        long minutes = Math.max(millis, 0) / MILLIS_PER_SECOND / SECONDS_PER_MINUTE;
        long hours = minutes / SECONDS_PER_MINUTE;
        if (hours > 0) return hours + " h " + minutes % SECONDS_PER_MINUTE + " min";
        return Math.max(minutes, 1) + " min";
    }
}
