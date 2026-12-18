package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraPreset;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;

class AuraStateTest {

    @Test
    void copyFollows() {
        AuraConfig base = AuraPreset.FIRE.defaults();
        assertEquals(AuraState.FOLLOWING, AuraState.of(base, base.copy()));
    }

    @Test
    void changedIntensityOverrides() {
        AuraConfig base = AuraPreset.FIRE.defaults();
        AuraConfig live = base.copy();
        live.setIntensity(0.9);
        assertEquals(AuraState.OVERRIDE, AuraState.of(base, live));
    }

    @Test
    void changedPresetOverrides() {
        assertEquals(AuraState.OVERRIDE, AuraState.of(AuraPreset.FIRE.defaults(), AuraPreset.HOLY.defaults()));
    }

    @Test
    void changedFlagOverrides() {
        AuraConfig base = AuraPreset.SHADOW.defaults();
        AuraConfig live = base.copy();
        live.setEmbers(!base.isEmbers());
        assertEquals(AuraState.OVERRIDE, AuraState.of(base, live));
    }

    @Test
    void missingBaselineFollows() {
        assertEquals(AuraState.FOLLOWING, AuraState.of(null, AuraPreset.FIRE.defaults()));
    }

    @Test
    void baselineSurvivesLiveEditsOfSameScene() {
        Scene scene = new Scene();
        AuraBaselines baselines = new AuraBaselines();
        AuraConfig first = baselines.of(scene, AuraSlot.NORMAL);
        double original = first.getIntensity();
        scene.getAura(AuraSlot.NORMAL).setIntensity(original == 1.0 ? 0.0 : 1.0);
        AuraConfig second = baselines.of(scene, AuraSlot.NORMAL);
        assertSame(first, second);
        assertEquals(original, second.getIntensity());
        assertEquals(AuraState.OVERRIDE, AuraState.of(second, scene.getAura(AuraSlot.NORMAL)));
    }

    @Test
    void newSceneRetakesBaseline() {
        AuraBaselines baselines = new AuraBaselines();
        AuraConfig first = baselines.of(new Scene(), AuraSlot.RAGED);
        assertNotSame(first, baselines.of(new Scene(), AuraSlot.RAGED));
    }
}
