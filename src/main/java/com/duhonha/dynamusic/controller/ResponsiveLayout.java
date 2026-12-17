package com.duhonha.dynamusic.controller;

import javafx.scene.layout.Region;

import java.util.function.Consumer;

final class ResponsiveLayout {

    private final Region root;
    private final LibraryVisibility library;
    private Consumer<Boolean> onCompactChanged = compact -> { };
    private LayoutWidth current = LayoutWidth.WIDE;

    ResponsiveLayout(Region root, LibraryVisibility library) {
        this.root = root;
        this.library = library;
        root.widthProperty().addListener((obs, oldWidth, newWidth) -> apply(newWidth.doubleValue()));
    }

    ResponsiveLayout onCompactChanged(Consumer<Boolean> listener) {
        onCompactChanged = listener;
        return this;
    }

    private void apply(double width) {
        if (width <= 0) return;
        LayoutWidth next = LayoutWidth.of(width);
        if (next == current) return;
        for (LayoutWidth each : LayoutWidth.values()) root.getStyleClass().remove(each.styleClass());
        if (!next.styleClass().isEmpty()) root.getStyleClass().add(next.styleClass());
        boolean narrow = next == LayoutWidth.NARROW;
        library.setStacked(narrow);
        onCompactChanged.accept(narrow);
        current = next;
    }
}
