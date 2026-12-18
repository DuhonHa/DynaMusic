package com.duhonha.dynamusic.service.scenefile;

import java.io.File;
import java.util.List;
import java.util.Locale;

public final class SceneFormat {

    public static final String FORMAT = "dynamusic-scene";
    public static final int VERSION = 1;
    public static final String EXPORT_EXTENSION = "dynascene.json";
    private static final List<String> SUFFIXES = List.of(".dynascene.json", ".dynascene");

    private SceneFormat() {
    }

    public static boolean hasSceneExtension(File file) {
        return suffixOf(file) != null;
    }

    public static boolean isSceneFile(File file) {
        return hasSceneExtension(file) && file.isFile();
    }

    public static String nameOf(File file) {
        String suffix = suffixOf(file);
        String name = file.getName();
        return suffix == null ? name : name.substring(0, name.length() - suffix.length());
    }

    private static String suffixOf(File file) {
        if (file == null) return null;
        String name = file.getName().toLowerCase(Locale.ROOT);
        return SUFFIXES.stream().filter(name::endsWith).findFirst().orElse(null);
    }
}
