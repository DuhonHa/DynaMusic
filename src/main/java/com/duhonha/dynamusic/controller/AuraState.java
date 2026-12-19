package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AuraConfig;

enum AuraState {
    FOLLOWING,
    OVERRIDE;

    static AuraState of(AuraConfig baseline, AuraConfig current) {
        if (baseline == null || current == null) return FOLLOWING;
        return same(baseline, current) ? FOLLOWING : OVERRIDE;
    }

    private static boolean same(AuraConfig a, AuraConfig b) {
        return a.getPreset() == b.getPreset()
                && a.getPrimaryColor().equalsIgnoreCase(b.getPrimaryColor())
                && a.getSecondaryColor().equalsIgnoreCase(b.getSecondaryColor())
                && a.getIntensity() == b.getIntensity()
                && a.getReactivity() == b.getReactivity()
                && a.isVignette() == b.isVignette()
                && a.isEdgeGlow() == b.isEdgeGlow()
                && a.isEmbers() == b.isEmbers()
                && a.isBackgroundPulse() == b.isBackgroundPulse();
    }
}
