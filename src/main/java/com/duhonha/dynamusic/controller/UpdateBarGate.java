package com.duhonha.dynamusic.controller;

final class UpdateBarGate {

    private boolean pending;
    private boolean listening;

    void updateReady() {
        pending = true;
    }

    void dismiss() {
        pending = false;
    }

    void listening(boolean on) {
        listening = on;
    }

    boolean visible() {
        return pending && listening;
    }
}
