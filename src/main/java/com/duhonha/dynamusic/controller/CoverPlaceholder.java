package com.duhonha.dynamusic.controller;

import javafx.scene.image.Image;

import java.net.URL;
import java.util.Objects;

final class CoverPlaceholder {

    static final String RESOURCE = "/images/cover-placeholder.png";

    private CoverPlaceholder() {
    }

    static URL resource() {
        return Objects.requireNonNull(CoverPlaceholder.class.getResource(RESOURCE));
    }

    static Image image() {
        return Holder.IMAGE;
    }

    private static final class Holder {
        private static final Image IMAGE = new Image(resource().toExternalForm(), true);
    }
}
