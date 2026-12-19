package com.duhonha.dynamusic.controller;

import java.io.File;
import java.util.Optional;

final class AddSelectedLabel {

    static final String FALLBACK = "Add selected";

    private AddSelectedLabel() {
    }

    static String of(Optional<File> selected) {
        if (selected.isEmpty()) return FALLBACK;
        File file = selected.get();
        if (file.isDirectory()) return "Add 1 folder";
        if (file.isFile()) return "Add 1 track";
        return FALLBACK;
    }
}
