package com.duhonha.dynamusic.controller;

import javafx.scene.Node;
import javafx.scene.layout.Region;

import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

final class ResponsiveLayout {

    private final Region root;
    private final Node content;
    private final LibraryVisibility library;
    private final BooleanSupplier libraryPreferred;
    private Consumer<Boolean> onCompactChanged = compact -> { };
    private LayoutWidth current = LayoutWidth.WIDE;

    ResponsiveLayout(Region root, Node content, LibraryVisibility library, BooleanSupplier libraryPreferred) {
        this.root = root;
        this.content = content;
        this.library = library;
        this.libraryPreferred = libraryPreferred;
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
        library.setSingleColumn(content, narrow);
        if (current == LayoutWidth.NARROW) library.set(libraryPreferred.getAsBoolean());
        onCompactChanged.accept(narrow);
        current = next;
    }
}
