package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.BackgroundConfig;
import com.duhonha.dynamusic.model.Scene;

import java.util.Objects;

record SlotSnapshot(AuraSlot slot, String trackPath, AuraConfig aura, BackgroundConfig background) {

    static SlotSnapshot of(Scene scene, AuraSlot slot) {
        if (slot == null) {
            return new SlotSnapshot(null, null, null, scene.getBackground().copy());
        }
        String track = slot == AuraSlot.ON_DEMAND ? null : scene.getAssignments().get(TrackType.valueOf(slot.name()));
        BackgroundConfig own = scene.hasOwnBackground(slot) ? scene.backgroundFor(slot).copy() : null;
        return new SlotSnapshot(slot, track, scene.getAura(slot).copy(), own);
    }

    boolean sameAs(SlotSnapshot other) {
        return other != null
                && slot == other.slot
                && Objects.equals(trackPath, other.trackPath)
                && sameAura(aura, other.aura)
                && sameBackground(background, other.background);
    }

    boolean trackDiffers(Scene scene) {
        if (slot == null || slot == AuraSlot.ON_DEMAND) return false;
        return !Objects.equals(trackPath, scene.getAssignments().get(TrackType.valueOf(slot.name())));
    }

    boolean auraDiffers(Scene scene) {
        return slot != null && !sameAura(aura, scene.getAura(slot));
    }

    void applyModelTo(Scene scene) {
        if (slot == null) {
            scene.setBackground(background.copy());
            return;
        }
        scene.setAura(slot, aura.copy());
        if (background == null) {
            scene.clearBackground(slot);
        } else {
            scene.setBackground(slot, background.copy());
        }
    }

    private static boolean sameBackground(BackgroundConfig a, BackgroundConfig b) {
        if (a == null || b == null) return a == b;
        return a.sameLook(b);
    }

    private static boolean sameAura(AuraConfig a, AuraConfig b) {
        if (a == null || b == null) return a == b;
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
