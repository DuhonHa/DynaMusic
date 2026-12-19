package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.component.IconButton;
import com.duhonha.dynamusic.component.Icons;
import javafx.application.Platform;
import javafx.geometry.Orientation;
import javafx.scene.Node;
import javafx.scene.control.SplitPane;

import java.util.function.DoubleConsumer;

final class LibraryVisibility implements LibraryModes.Panel {

    static final double DEFAULT_DIVIDER = 0.3;
    private static final double MIN_DIVIDER = 0.1;
    private static final double MAX_DIVIDER = 0.9;
    private static final double STACKED_DIVIDER = 0.45;

    private final SplitPane split;
    private final Node library;
    private final Node rail;
    private final DoubleConsumer onDividerMoved;
    private double dividerPosition = DEFAULT_DIVIDER;
    private boolean applying = false;
    private boolean stacked = false;

    LibraryVisibility(SplitPane split, Node library, Node rail, IconButton collapse, IconButton expand,
                      DoubleConsumer onDividerMoved) {
        this.split = split;
        this.library = library;
        this.rail = rail;
        this.onDividerMoved = onDividerMoved;
        collapse.setIcon(Icons.CHEVRON_LEFT);
        collapse.setHint("Hide library");
        expand.setIcon(Icons.CHEVRON_RIGHT);
        expand.setHint("Show library");
        watchDivider();
        syncRail();
    }

    static double sanitize(double position) {
        if (Double.isNaN(position) || position < MIN_DIVIDER || position > MAX_DIVIDER) return DEFAULT_DIVIDER;
        return position;
    }

    @Override
    public boolean isVisible() {
        return split.getItems().contains(library);
    }

    void setDividerPosition(double position) {
        dividerPosition = sanitize(position);
        if (isVisible()) applyDivider();
    }

    @Override
    public void set(boolean visible) {
        if (visible == isVisible()) {
            syncRail();
            return;
        }
        if (visible) show();
        else hide();
        syncRail();
    }

    void setStacked(boolean on) {
        if (on == stacked) return;
        if (on && isVisible()) dividerPosition = sanitize(split.getDividerPositions()[0]);
        stacked = on;
        split.setOrientation(on ? Orientation.VERTICAL : Orientation.HORIZONTAL);
        if (!isVisible()) return;
        applyDivider();
        Platform.runLater(this::applyDivider);
    }

    private void show() {
        split.getItems().add(0, library);
        watchDivider();
        applyDivider();
        Platform.runLater(this::applyDivider);
    }

    private void hide() {
        if (!stacked) dividerPosition = sanitize(split.getDividerPositions()[0]);
        split.getItems().remove(library);
    }

    private void applyDivider() {
        applying = true;
        try {
            split.setDividerPositions(stacked ? STACKED_DIVIDER : dividerPosition);
        } finally {
            applying = false;
        }
    }

    private void watchDivider() {
        if (split.getDividers().isEmpty()) return;
        split.getDividers().get(0).positionProperty().addListener((obs, oldValue, newValue) -> {
            if (applying || stacked) return;
            dividerPosition = sanitize(newValue.doubleValue());
            onDividerMoved.accept(dividerPosition);
        });
    }

    private void syncRail() {
        rail.setVisible(!isVisible());
        rail.setManaged(!isVisible());
    }
}
