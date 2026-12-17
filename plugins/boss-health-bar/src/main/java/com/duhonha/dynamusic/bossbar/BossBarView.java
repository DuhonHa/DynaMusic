package com.duhonha.dynamusic.bossbar;

import javafx.animation.Animation;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.util.Duration;

final class BossBarView {

    private static final double BAR_WIDTH = 480;
    private static final double BAR_HEIGHT = 22;
    private static final double TOP_OFFSET = 28;
    private static final Duration DRAIN = Duration.millis(400);
    private static final Duration TRAIL_END = Duration.millis(1000);

    private final VBox root;
    private final Label nameLabel = new Label();
    private final Label statusLabel = new Label("DEFEATED");
    private final DoubleProperty fill = new SimpleDoubleProperty(1.0);
    private final DoubleProperty trail = new SimpleDoubleProperty(1.0);
    private Timeline animation;

    BossBarView(Pane overlay) {
        nameLabel.getStyleClass().add("boss-bar-name");
        statusLabel.getStyleClass().add("boss-bar-status");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        HBox nameRow = new HBox(8, nameLabel, spacer, statusLabel);
        nameRow.setAlignment(Pos.CENTER_LEFT);

        Region track = new Region();
        track.getStyleClass().add("boss-bar-track");
        StackPane bar = new StackPane(track);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.setPrefHeight(BAR_HEIGHT);
        bar.setMinHeight(BAR_HEIGHT);
        bar.getChildren().addAll(strip(bar, trail, "boss-bar-trail"), strip(bar, fill, "boss-bar-fill"));

        root = new VBox(4, nameRow, bar);
        root.getStyleClass().add("boss-bar");
        root.setMouseTransparent(true);
        root.setPrefWidth(BAR_WIDTH);
        root.setMinWidth(BAR_WIDTH);
        root.setMaxWidth(BAR_WIDTH);
        root.setLayoutY(TOP_OFFSET);
        root.layoutXProperty().bind(overlay.widthProperty().subtract(root.widthProperty()).divide(2));
        overlay.getChildren().add(root);
    }

    private static Region strip(StackPane bar, DoubleProperty fraction, String styleClass) {
        Region region = new Region();
        region.getStyleClass().add(styleClass);
        region.prefWidthProperty().bind(bar.widthProperty().multiply(fraction));
        region.maxWidthProperty().bind(bar.widthProperty().multiply(fraction));
        return region;
    }

    void show(String name, BossHealth health, boolean animate) {
        nameLabel.setText(name);
        statusLabel.setVisible(health.isDefeated());
        setStyleClass("defeated", health.isDefeated());
        setStyleClass("low", health.isLow() && !health.isDefeated());
        double target = health.fraction();
        if (animate) {
            animateTo(target);
        } else if (animation == null || animation.getStatus() != Animation.Status.RUNNING) {
            fill.set(target);
            trail.set(target);
        }
    }

    void stop() {
        if (animation != null) animation.stop();
    }

    private void animateTo(double target) {
        if (animation != null) animation.stop();
        if (target >= trail.get()) trail.set(target);
        double trailFrom = trail.get();
        animation = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(trail, trailFrom)),
                new KeyFrame(DRAIN, new KeyValue(fill, target, Interpolator.EASE_OUT),
                        new KeyValue(trail, trailFrom)),
                new KeyFrame(TRAIL_END, new KeyValue(trail, target, Interpolator.EASE_BOTH)));
        animation.play();
    }

    private void setStyleClass(String name, boolean on) {
        root.getStyleClass().remove(name);
        if (on) root.getStyleClass().add(name);
    }
}
