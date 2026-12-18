package com.duhonha.dynamusic.controller;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.scene.image.ImageView;
import javafx.scene.image.WritableImage;
import javafx.util.Duration;

import java.util.function.BooleanSupplier;
import java.util.function.DoubleFunction;

final class AmbianceThumbnail {

    static final double WIDTH = 128;
    static final double HEIGHT = 72;

    private static final Duration PERIOD = Duration.seconds(1);

    private final ImageView view;
    private final DoubleFunction<WritableImage> capture;
    private final BooleanSupplier wanted;
    private final Runnable onTick;
    private final Timeline timer = new Timeline(new KeyFrame(PERIOD, e -> tick()));

    AmbianceThumbnail(ImageView view, DoubleFunction<WritableImage> capture, BooleanSupplier wanted,
                      Runnable onTick) {
        this.view = view;
        this.capture = capture;
        this.wanted = wanted;
        this.onTick = onTick;
        view.setFitWidth(WIDTH);
        view.setFitHeight(HEIGHT);
        view.setPreserveRatio(true);
        timer.setCycleCount(Timeline.INDEFINITE);
    }

    void start() {
        if (timer.getStatus() == Timeline.Status.RUNNING) return;
        tick();
        timer.play();
    }

    void stop() {
        timer.stop();
        view.setImage(null);
    }

    private void tick() {
        onTick.run();
        if (!wanted.getAsBoolean()) return;
        WritableImage image = capture.apply(WIDTH);
        if (image != null) view.setImage(image);
    }
}
