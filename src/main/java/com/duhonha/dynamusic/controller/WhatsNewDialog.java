package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.ReleaseNotes;
import com.duhonha.dynamusic.service.ReleaseNotes.Release;
import com.duhonha.dynamusic.service.UpdateManager;
import javafx.geometry.Insets;
import javafx.scene.control.ButtonBar;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Dialog;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.util.List;

final class WhatsNewDialog {

    private static final String TITLE = "What's new";
    private static final String CLOSE_LABEL = "Got it";
    private static final String NO_NOTES = "There are no release notes for this version.";
    private static final double WIDTH = 460;
    private static final double MAX_HEIGHT = 420;
    private static final double RELEASE_SPACING = 16;
    private static final double CHANGE_SPACING = 6;
    private static final double PADDING = 16;

    private WhatsNewDialog() {}

    static void showCurrent(Window owner) {
        List<Release> notes = ReleaseNotes.forVersion(ReleaseNotes.bundled(), UpdateManager.get().currentVersion());
        if (notes.isEmpty()) {
            Label empty = new Label(NO_NOTES);
            empty.setPadding(new Insets(PADDING));
            ThemedDialog.inform(owner, TITLE, empty, CLOSE_LABEL);
            return;
        }
        show(owner, notes);
    }

    static void show(Window owner, List<Release> releases) {
        VBox content = new VBox(RELEASE_SPACING);
        content.setPadding(new Insets(PADDING));
        content.setPrefWidth(WIDTH);
        for (Release release : releases) content.getChildren().add(section(release));

        ScrollPane scroll = new ScrollPane(content);
        scroll.setFitToWidth(true);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setMaxHeight(MAX_HEIGHT);
        scroll.setPrefViewportHeight(Math.min(MAX_HEIGHT, estimatedHeight(releases)));
        scroll.getStyleClass().add("whats-new-scroll");

        Dialog<ButtonType> dialog = new Dialog<>();
        dialog.setTitle(TITLE);
        dialog.setHeaderText(null);
        dialog.getDialogPane().setContent(scroll);
        ButtonType close = new ButtonType(CLOSE_LABEL, ButtonBar.ButtonData.CANCEL_CLOSE);
        dialog.getDialogPane().getButtonTypes().add(close);
        ThemedDialog.theme(dialog, owner, close);
        dialog.show();
    }

    private static VBox section(Release release) {
        Label heading = new Label("Version " + release.version());
        heading.getStyleClass().add("whats-new-version");
        VBox section = new VBox(CHANGE_SPACING, heading);
        for (String change : release.changes()) {
            Label line = new Label("•  " + change);
            line.setWrapText(true);
            line.getStyleClass().add("whats-new-change");
            section.getChildren().add(line);
        }
        return section;
    }

    private static double estimatedHeight(List<Release> releases) {
        int lines = releases.stream().mapToInt(r -> 2 + r.changes().size() * 2).sum();
        return lines * 18.0 + 2 * PADDING;
    }
}
