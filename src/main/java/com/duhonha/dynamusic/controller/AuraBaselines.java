package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AuraConfig;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;

import java.util.EnumMap;
import java.util.Map;

final class AuraBaselines {

    private final Map<AuraSlot, AuraConfig> snapshots = new EnumMap<>(AuraSlot.class);
    private Scene scene;

    AuraConfig of(Scene owner, AuraSlot slot) {
        if (owner != scene) {
            snapshots.clear();
            scene = owner;
        }
        return snapshots.computeIfAbsent(slot, key -> owner.getAura(key).copy());
    }
}
