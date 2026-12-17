package com.duhonha.dynamusic.bossbar;

enum LowHealthAction {

    NOTHING("nothing"),
    RAGED("Raged"),
    RAGED_AND_PLAY("Raged + music");

    static final LowHealthAction DEFAULT = RAGED;

    private final String label;

    LowHealthAction(String label) {
        this.label = label;
    }

    String text() {
        return "At " + BossHealth.LOW_PERCENT + "%: " + label;
    }

    boolean switchesMood() {
        return this != NOTHING;
    }

    boolean startsPlaying() {
        return this == RAGED_AND_PLAY;
    }

    LowHealthAction next() {
        LowHealthAction[] all = values();
        return all[(ordinal() + 1) % all.length];
    }

    static LowHealthAction parse(String name) {
        for (LowHealthAction action : values()) {
            if (action.name().equals(name)) return action;
        }
        return DEFAULT;
    }
}
