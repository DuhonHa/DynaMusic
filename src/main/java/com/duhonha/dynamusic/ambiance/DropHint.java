package com.duhonha.dynamusic.ambiance;

import com.duhonha.dynamusic.model.AuraSlot;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;

import java.util.Locale;

final class DropHint {

    private static final double FONT_SIZE = 22;
    private static final double PADDING_V = 12;
    private static final double PADDING_H = 24;

    private final StackPane host;
    private final Label label = new Label();

    DropHint(StackPane host) {
        this.host = host;
        label.setFont(Font.font(Font.getDefault().getFamily(), FontWeight.BOLD, FONT_SIZE));
        label.setTextFill(Color.WHITE);
        label.setPadding(new Insets(PADDING_V, PADDING_H, PADDING_V, PADDING_H));
        label.setStyle("-fx-background-color: rgba(0,0,0,0.65); -fx-background-radius: 8;");
        label.setMouseTransparent(true);
        StackPane.setAlignment(label, Pos.CENTER);
    }

    static String text(AuraSlot slot) {
        String name = slot.name().replace('_', ' ').toLowerCase(Locale.ROOT);
        return "Background for " + Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    void show(AuraSlot slot) {
        label.setText(text(slot));
        if (!host.getChildren().contains(label)) host.getChildren().add(label);
    }

    void hide() {
        host.getChildren().remove(label);
    }
}
