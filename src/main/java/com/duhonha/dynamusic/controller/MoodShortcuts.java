package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AppMode;

final class MoodShortcuts {

    private MoodShortcuts() {
    }

    static boolean enabled(AppMode appMode) {
        return appMode == AppMode.SESSION;
    }
}
