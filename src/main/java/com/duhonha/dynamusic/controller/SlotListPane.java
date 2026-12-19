package com.duhonha.dynamusic.controller;

import javafx.scene.control.Label;
import javafx.scene.control.Separator;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Function;

final class SlotListPane extends VBox {

    private static final String SELECTED = "slot-row-selected";

    private final Map<EditorEntry, HBox> rows = new EnumMap<>(EditorEntry.class);
    private final Map<EditorEntry, Label> summaries = new EnumMap<>(EditorEntry.class);
    private final Function<EditorEntry, String> summarizer;

    SlotListPane(Function<EditorEntry, String> summarizer, Consumer<EditorEntry> onPick) {
        this.summarizer = summarizer;
        getStyleClass().add("slot-list");
        setSpacing(2);
        for (EditorEntry entry : EditorEntry.values()) {
            if (entry == EditorEntry.ON_DEMAND) getChildren().add(new Separator());
            HBox row = buildRow(entry);
            row.setOnMouseClicked(e -> onPick.accept(entry));
            rows.put(entry, row);
            getChildren().add(row);
        }
    }

    void select(EditorEntry selected) {
        rows.forEach((entry, row) -> {
            row.getStyleClass().remove(SELECTED);
            if (entry == selected) row.getStyleClass().add(SELECTED);
        });
    }

    void refreshSummaries() {
        summaries.forEach((entry, label) -> label.setText(summarizer.apply(entry)));
    }

    private HBox buildRow(EditorEntry entry) {
        Region bar = new Region();
        bar.getStyleClass().add("slot-bar");
        if (entry.barColor() != null) bar.setStyle("-fx-background-color: " + entry.barColor() + ";");
        Label name = new Label(entry.label());
        name.getStyleClass().add("slot-name");
        Label summary = new Label(summarizer.apply(entry));
        summary.getStyleClass().add("slot-summary");
        summaries.put(entry, summary);
        VBox text = new VBox(2, name, summary);
        HBox row = new HBox(8, bar, text);
        row.getStyleClass().add("slot-row");
        return row;
    }
}
