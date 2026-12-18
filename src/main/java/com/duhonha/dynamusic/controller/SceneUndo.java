package com.duhonha.dynamusic.controller;

import java.util.Optional;

final class SceneUndo {

    static final long COALESCE_MS = 1500;

    private SlotSnapshot before;
    private long recordedAt;

    void record(SlotSnapshot snapshot, long nowMs) {
        boolean sameBurst = before != null
                && before.slot() == snapshot.slot()
                && nowMs - recordedAt < COALESCE_MS;
        recordedAt = nowMs;
        if (!sameBurst) before = snapshot;
    }

    boolean available() {
        return before != null;
    }

    Optional<SlotSnapshot> take() {
        SlotSnapshot taken = before;
        before = null;
        return Optional.ofNullable(taken);
    }

    void clear() {
        before = null;
    }
}
