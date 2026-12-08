package com.marianocarrizo.dynamusic.controller;

import javafx.scene.Node;
import javafx.scene.control.CheckBox;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

final class OutputSection {

    static final String EXCLUSIVE_LABEL = "Exclusive output (bit-perfect)";
    static final String EXCLUSIVE_HINT = "Falls back to shared output when the device is busy";
    private static final double SPACING = 4;

    private OutputSection() {}

    static Node create(boolean exclusive, Consumer<Boolean> onExclusive) {
        CheckBox exclusiveBox = new CheckBox(EXCLUSIVE_LABEL);
        exclusiveBox.setSelected(exclusive);
        exclusiveBox.selectedProperty().addListener((observable, previous, now) -> onExclusive.accept(now));
        Label hint = new Label(EXCLUSIVE_HINT);
        hint.getStyleClass().add("now-playing-detail");
        return new VBox(SPACING, exclusiveBox, hint);
    }
}