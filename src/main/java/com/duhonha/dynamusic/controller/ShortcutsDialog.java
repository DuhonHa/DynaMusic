package com.duhonha.dynamusic.controller;

import javafx.geometry.Insets;
import javafx.scene.control.Label;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

final class ShortcutsDialog {

    private static final String TITLE = "Keyboard shortcuts";
    private static final String CLOSE_LABEL = "Got it";
    private static final String[][] MAIN = {
        {"Space", "Play or pause"},
        {"1–4", "Switch mood in Session"},
        {"Ctrl+F", "Search the library"},
        {"Ctrl+V", "Paste files, folders or playlists"},
        {"Delete", "Remove the selected track from a playlist"},
        {"Enter", "Play the selected item"},
    };
    private static final String[][] PLAYERS_WINDOW = {
        {"1–4", "Switch mood"},
        {"Space", "Play or pause"},
        {"F11", "Fullscreen"},
        {"Esc", "Exit fullscreen"},
    };
    private static final double WIDTH = 440;
    private static final double PADDING = 16;
    private static final double SECTION_SPACING = 14;
    private static final double GRID_GAP = 8;
    private static final double KEYS_WIDTH = 90;

    private ShortcutsDialog() {}

    static void show(Window owner) {
        VBox content = new VBox(SECTION_SPACING,
                section("General", MAIN), section("Players' window", PLAYERS_WINDOW));
        content.setPadding(new Insets(PADDING));
        content.setPrefWidth(WIDTH);
        ThemedDialog.inform(owner, TITLE, content, CLOSE_LABEL);
    }

    private static VBox section(String name, String[][] rows) {
        Label heading = new Label(name);
        heading.getStyleClass().add("shortcut-section");
        GridPane grid = new GridPane();
        grid.setHgap(GRID_GAP);
        grid.setVgap(GRID_GAP);
        for (int i = 0; i < rows.length; i++) {
            Label keys = new Label(rows[i][0]);
            keys.getStyleClass().add("shortcut-keys");
            keys.setMinWidth(KEYS_WIDTH);
            Label action = new Label(rows[i][1]);
            action.setWrapText(true);
            action.getStyleClass().add("shortcut-action");
            grid.addRow(i, keys, action);
        }
        return new VBox(GRID_GAP, heading, grid);
    }
}
