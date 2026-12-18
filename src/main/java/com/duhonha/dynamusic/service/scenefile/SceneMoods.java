package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.model.AuraSlot;

import java.util.Locale;
import java.util.Optional;

final class SceneMoods {

    private SceneMoods() {
    }

    static Optional<AuraSlot> slotOf(String key) {
        String normalized = key.toLowerCase(Locale.ROOT).replaceAll("[\\s_-]", "");
        for (AuraSlot slot : AuraSlot.values()) {
            if (slot.name().toLowerCase(Locale.ROOT).replace("_", "").equals(normalized)) return Optional.of(slot);
        }
        return Optional.empty();
    }

    static String keyOf(AuraSlot slot) {
        return slot == AuraSlot.ON_DEMAND ? "onDemand" : slot.name().toLowerCase(Locale.ROOT);
    }
}
