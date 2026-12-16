package com.duhonha.dynamusic.controller;

import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.StackPane;

import java.util.Optional;

final class CoverBox extends StackPane {

    private final ImageView image = new ImageView();

    CoverBox(double size) {
        getStyleClass().add("album-cover");
        setMinSize(size, size);
        setPrefSize(size, size);
        setMaxSize(size, size);
        image.setFitWidth(size);
        image.setFitHeight(size);
        image.setPreserveRatio(true);
        image.setSmooth(true);
        getChildren().add(image);
    }

    void loading() {
        image.setImage(null);
    }

    void resolved(Optional<Image> art) {
        image.setImage(art.orElseGet(CoverPlaceholder::image));
    }
}
