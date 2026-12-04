package com.duhonha.dynamusic.config;

public final class AmbianceIntroduction {

    private AmbianceIntroduction() {
    }

    public static boolean isIntroduced(Boolean stored) {
        return stored == null || stored;
    }
}
