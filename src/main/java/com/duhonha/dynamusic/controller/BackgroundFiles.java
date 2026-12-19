package com.duhonha.dynamusic.controller;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class BackgroundFiles {

    private static final Set<String> EXTENSIONS =
            Set.of("png", "jpg", "jpeg", "bmp", "gif", "mp4", "avi");

    private BackgroundFiles() {
    }

    static boolean isSupported(File file) {
        if (file == null || !file.isFile()) return false;
        String name = file.getName().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot >= 0 && EXTENSIONS.contains(name.substring(dot + 1));
    }

    static File firstSupported(List<File> files) {
        if (files == null) return null;
        for (File file : files) {
            if (isSupported(file)) return file;
        }
        return null;
    }
}
