package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AuraSlot;

import java.util.List;
import java.util.Optional;

final class SceneUndo {

    static final long COALESCE_MS = 1500;

    private List<SlotSnapshot> before = List.of();
    private long recordedAt;

    void record(List<SlotSnapshot> snapshots, long nowMs) {
        if (snapshots.isEmpty()) return;
        boolean sameBurst = !before.isEmpty()
                && slots(before).equals(slots(snapshots))
                && nowMs - recordedAt < COALESCE_MS;
        recordedAt = nowMs;
        if (!sameBurst) before = List.copyOf(snapshots);
    }

    boolean available() {
        return !before.isEmpty();
    }

    Optional<List<SlotSnapshot>> take() {
        List<SlotSnapshot> taken = before;
        before = List.of();
        return taken.isEmpty() ? Optional.empty() : Optional.of(taken);
    }

    void clear() {
        before = List.of();
    }

    private static List<AuraSlot> slots(List<SlotSnapshot> snapshots) {
        return snapshots.stream().map(SlotSnapshot::slot).toList();
    }
}
