package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AuraSlot;

enum EditorEntry {
    PAUSED(AuraSlot.PAUSED, "Paused", "#95a5a6"),
    NORMAL(AuraSlot.NORMAL, "Normal", "#2ecc71"),
    RAGED(AuraSlot.RAGED, "Raged", "#e74c3c"),
    ADVANTAGE(AuraSlot.ADVANTAGE, "Advantage", "#3498db"),
    ON_DEMAND(AuraSlot.ON_DEMAND, "Live aura defaults", null),
    SCENE_BACKGROUND(null, "Scene background", null);

    private final AuraSlot slot;
    private final String label;
    private final String barColor;

    EditorEntry(AuraSlot slot, String label, String barColor) {
        this.slot = slot;
        this.label = label;
        this.barColor = barColor;
    }

    AuraSlot slot() { return slot; }

    String label() { return label; }

    String barColor() { return barColor; }

    boolean isMood() { return barColor != null; }
}
