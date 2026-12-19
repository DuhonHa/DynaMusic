package com.duhonha.dynamusic.controller;

final class UpdateBarGate {

    private boolean pending;
    private boolean listening;
    private boolean revealed;

    void updateReady() {
        pending = true;
    }

    void dismiss() {
        pending = false;
        revealed = false;
    }

    void listening(boolean on) {
        listening = on;
    }

    boolean visible() {
        return pending && (listening || revealed);
    }

    void reveal() {
        revealed = pending;
    }

    boolean menuHint() {
        return pending && !visible();
    }
}
