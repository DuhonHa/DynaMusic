package com.duhonha.dynamusic.bossbar;

import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.util.function.Consumer;

final class BossControls {

    interface Actions {
        void rename(String name);

        void changeMax(int max);

        void setHealth(int value);

        void cycleOnLow();
    }

    static final String HIT_PROMPT = "-25 damage, +10 heal, 50 sets HP";

    private final Actions actions;
    private final TextField nameField = new TextField();
    private final TextField maxField = new TextField();
    private final TextField hitField = new TextField();
    private final Label hpLabel = new Label();
    private final Button onLowButton = new Button();
    private BossHealth health;

    BossControls(Pane pane, Actions actions) {
        this.actions = actions;
        commitOnEnterOrLeave(nameField, actions::rename);
        commitOnEnterOrLeave(maxField, this::commitMax);
        maxField.setPrefWidth(70);
        HBox.setHgrow(nameField, Priority.ALWAYS);
        HBox names = row(new Label("Name"), nameField, new Label("Max HP"), maxField);

        hpLabel.getStyleClass().add("boss-controls-hp");
        HBox quick = row(hpLabel, step(-10), step(-1), step(1), step(10), full());

        hitField.setPromptText(HIT_PROMPT);
        hitField.setOnAction(e -> {
            if (health != null) HealthInput.resolve(hitField.getText(), health.current()).ifPresent(actions::setHealth);
            hitField.clear();
        });
        HBox.setHgrow(hitField, Priority.ALWAYS);
        HBox hit = row(hitField);

        onLowButton.setOnAction(e -> actions.cycleOnLow());
        HBox onLow = row(onLowButton);

        VBox box = new VBox(8, names, quick, hit, onLow);
        box.getStyleClass().add("boss-controls");
        pane.getChildren().setAll(box);
    }

    void show(String name, BossHealth current, LowHealthAction onLow) {
        this.health = current;
        if (!nameField.isFocused()) nameField.setText(name);
        if (!maxField.isFocused()) maxField.setText(String.valueOf(current.max()));
        hpLabel.setText("HP " + current.current() + " / " + current.max());
        onLowButton.setText(onLow.text());
    }

    private Button step(int delta) {
        Button button = new Button(delta > 0 ? "+" + delta : String.valueOf(delta));
        button.setOnAction(e -> {
            if (health != null) actions.setHealth(health.current() + delta);
        });
        return button;
    }

    private Button full() {
        Button button = new Button("Full");
        button.setOnAction(e -> {
            if (health != null) actions.setHealth(health.max());
        });
        return button;
    }

    private static HBox row(Node... nodes) {
        HBox row = new HBox(8, nodes);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private void commitMax(String text) {
        try {
            actions.changeMax(Integer.parseInt(text.trim()));
        } catch (NumberFormatException e) {
            if (health != null) maxField.setText(String.valueOf(health.max()));
        }
    }

    private static void commitOnEnterOrLeave(TextField field, Consumer<String> commit) {
        field.setOnAction(e -> commit.accept(field.getText()));
        field.focusedProperty().addListener((obs, was, focused) -> {
            if (!focused) commit.accept(field.getText());
        });
    }
}
