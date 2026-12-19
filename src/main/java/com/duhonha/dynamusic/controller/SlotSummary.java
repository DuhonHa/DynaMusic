package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.enums.TrackType;
import com.duhonha.dynamusic.model.AuraSlot;
import com.duhonha.dynamusic.model.Scene;

import java.io.File;

final class SlotSummary {

    private static final String SEPARATOR = " \u00b7 ";

    private SlotSummary() {}

    static String of(Scene scene, EditorEntry entry) {
        if (entry.slot() == null) return sceneBackground(scene);
        String preset = capitalize(scene.getAura(entry.slot()).getPreset().name());
        if (entry.slot() == AuraSlot.ON_DEMAND) return preset;
        String path = scene.getAssignments().get(TrackType.valueOf(entry.slot().name()));
        return preset + SEPARATOR + (path == null ? "No track" : title(path));
    }

    static String sceneBackground(Scene scene) {
        String path = scene.getBackground().getPath();
        return path == null || path.isBlank() ? "No background" : new File(path).getName();
    }

    static String title(String path) {
        String name = new File(path).getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    static String capitalize(String enumName) {
        String s = enumName.replace('_', ' ').toLowerCase();
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
