package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.audio.PlaybackSupport;
import javafx.scene.control.Control;
import javafx.scene.control.Tooltip;

import java.io.File;

final class UnplayableStyle {

    static final String STYLE_CLASS = "track-unplayable";

    static final String MISSING_MESSAGE = "File not found. Set your library folder and drop the playlist again "
            + "so DynaMusic can find it.";

    private static final Tooltip TOOLTIP = new Tooltip(PlaybackSupport.FFMPEG_MISSING_MESSAGE);
    private static final Tooltip MISSING_TOOLTIP = new Tooltip(MISSING_MESSAGE);

    private UnplayableStyle() {}

    static void apply(Control cell, File file) {
        show(cell, file != null && PlaybackSupport.isBlockedByMissingFfmpeg(file) ? TOOLTIP : null);
    }

    static void applyToPlaylistRow(Control cell, File file) {
        if (file != null && !file.exists()) {
            show(cell, MISSING_TOOLTIP);
            return;
        }
        apply(cell, file);
    }

    private static void show(Control cell, Tooltip reason) {
        cell.getStyleClass().remove(STYLE_CLASS);
        cell.setTooltip(null);
        if (reason == null) return;
        cell.getStyleClass().add(STYLE_CLASS);
        cell.setTooltip(reason);
    }
}
