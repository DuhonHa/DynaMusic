package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.AudioFileCollector;

import java.io.File;
import java.util.List;
import java.util.Locale;
import java.util.Set;

enum MoodDropKind {
    AUDIO, BACKGROUND, NONE;

    private static final Set<String> BACKGROUND_EXT = Set.of("png", "jpg", "jpeg", "bmp", "gif", "mp4", "avi");

    static MoodDropKind of(List<File> files) {
        if (files.stream().anyMatch(MoodDropKind::isAudio)) return AUDIO;
        if (firstBackground(files) != null) return BACKGROUND;
        return NONE;
    }

    static File firstBackground(List<File> files) {
        for (File f : files) {
            if (f.isFile() && BACKGROUND_EXT.contains(extension(f))) return f;
        }
        return null;
    }

    private static boolean isAudio(File f) {
        return f.isFile() && AudioFileCollector.isAudioFile(f);
    }

    private static String extension(File f) {
        String name = f.getName();
        int dot = name.lastIndexOf('.');
        return dot < 0 ? "" : name.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
