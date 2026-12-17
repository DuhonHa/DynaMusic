package com.duhonha.dynamusic.beatpulse;

import com.duhonha.dynamusic.plugin.api.AudioLevels;
import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.ColorPicker;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.paint.Color;

public final class BeatPulsePlugin implements DynaPlugin {

    private static final String KEY_COLOR = "color";
    private static final Color DEFAULT_COLOR = Color.web("#7ecfff");
    private static final int RINGS = 3;

    private final Pulse pulse = new Pulse();
    private PluginContext context;
    private Canvas canvas;
    private Color color = DEFAULT_COLOR;

    @Override
    public String id() {
        return "beat-pulse";
    }

    @Override
    public String name() {
        return "Beat pulse";
    }

    @Override
    public String description() {
        return "Rings on the scene that pulse with the music.";
    }

    @Override
    public void start(PluginContext ctx) {
        this.context = ctx;
        color = readColor(ctx);
        Pane background = ctx.ambiance().background();
        canvas = new Canvas();
        canvas.widthProperty().bind(background.widthProperty());
        canvas.heightProperty().bind(background.heightProperty());
        background.getChildren().add(canvas);
        ctx.ambiance().onAudioFrame(this::draw);
        ColorPicker picker = new ColorPicker(color);
        picker.setOnAction(e -> {
            color = picker.getValue();
            ctx.settings().addProperty(KEY_COLOR, color.toString());
            ctx.saveSettings();
        });
        ctx.controls().getChildren().add(new HBox(8, new Label("Ring color"), picker));
    }

    @Override
    public void stop() {
        if (context != null) {
            context.ambiance().background().getChildren().remove(canvas);
            context.controls().getChildren().clear();
        }
        context = null;
        canvas = null;
    }

    private void draw(AudioLevels levels) {
        if (canvas == null) return;
        pulse.feed(levels.bass(), levels.beatCount(), levels.beatStrength());
        double w = canvas.getWidth();
        double h = canvas.getHeight();
        GraphicsContext g = canvas.getGraphicsContext2D();
        g.clearRect(0, 0, w, h);
        double base = Math.min(w, h) * 0.18;
        for (int i = 0; i < RINGS; i++) {
            double radius = base * (1 + i * 0.55) * (1 + pulse.level() * 0.35);
            double alpha = Math.max(0, 0.55 - i * 0.15) * (0.35 + pulse.level() * 0.65);
            g.setStroke(color.deriveColor(0, 1, 1, alpha));
            g.setLineWidth(2 + pulse.flash() * 6);
            g.strokeOval(w / 2 - radius, h / 2 - radius, radius * 2, radius * 2);
        }
    }

    private static Color readColor(PluginContext ctx) {
        try {
            return Color.web(ctx.settings().get(KEY_COLOR).getAsString());
        } catch (RuntimeException e) {
            return DEFAULT_COLOR;
        }
    }
}
