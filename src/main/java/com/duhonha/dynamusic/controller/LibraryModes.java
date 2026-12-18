package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AppMode;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;

final class LibraryModes {

    interface Panel {
        boolean isVisible();

        void set(boolean visible);
    }

    private final Panel panel;
    private final Consumer<Boolean> persistListen;
    private final Map<AppMode, Boolean> collapsed = new EnumMap<>(AppMode.class);
    private AppMode mode;

    LibraryModes(Panel panel, AppMode initial, Consumer<Boolean> persistListen) {
        this.panel = panel;
        this.persistListen = persistListen;
        collapsed.put(AppMode.LISTEN, false);
        collapsed.put(AppMode.SESSION, true);
        this.mode = initial;
        apply();
    }

    void restoreListen(boolean listenCollapsed) {
        collapsed.put(AppMode.LISTEN, listenCollapsed);
        apply();
    }

    void enter(AppMode next) {
        if (next == null || next == mode) return;
        collapsed.put(mode, !panel.isVisible());
        mode = next;
        apply();
    }

    void toggle() {
        panel.set(!panel.isVisible());
        collapsed.put(mode, !panel.isVisible());
        if (mode == AppMode.LISTEN) persistListen.accept(!panel.isVisible());
    }

    private void apply() {
        panel.set(!collapsed.get(mode));
    }
}
