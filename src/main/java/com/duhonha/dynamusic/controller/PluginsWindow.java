package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.plugin.PluginException;
import com.duhonha.dynamusic.plugin.PluginInfo;
import com.duhonha.dynamusic.plugin.PluginManager;
import javafx.application.Platform;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.ToggleButton;
import javafx.scene.input.Clipboard;
import javafx.scene.input.DragEvent;
import javafx.scene.input.KeyCode;
import javafx.scene.input.TransferMode;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.awt.Desktop;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class PluginsWindow {

    static final String TITLE = "Plugins";
    static final String DROP_HINT = "Drop a plugin .jar here, or copy it and press Ctrl+V";
    static final String EMPTY = "No plugins installed yet.";
    static final String TRUST_WARNING = "Plugins run code on your computer with the same access as DynaMusic. "
            + "Install only plugins from people you trust.";
    private static final String STYLESHEET = "/styles/dark-theme.css";

    private static PluginsWindow open;

    private final PluginManager manager;
    private final Stage stage = new Stage();
    private final VBox list = new VBox(10);
    private final Label status = new Label();

    private PluginsWindow(Window owner, PluginManager manager) {
        this.manager = manager;
        Label heading = new Label("Installed plugins");
        heading.getStyleClass().add("plugins-name");
        ScrollPane scroll = new ScrollPane(list);
        scroll.setFitToWidth(true);
        scroll.getStyleClass().add("plugins-scroll");
        VBox.setVgrow(scroll, Priority.ALWAYS);

        Label drop = new Label(DROP_HINT);
        drop.setMaxWidth(Double.MAX_VALUE);
        drop.setAlignment(Pos.CENTER);
        drop.getStyleClass().add("plugins-drop");
        status.setWrapText(true);
        status.getStyleClass().add("plugins-status");
        Button folder = new Button("Open plugins folder");
        folder.getStyleClass().add("btn-secondary");
        folder.setOnAction(e -> openFolder());
        HBox footer = new HBox(10, folder);

        VBox root = new VBox(12, heading, scroll, drop, status, footer);
        root.setPadding(new Insets(16));
        root.getStyleClass().add("main-container");
        root.setOnDragOver(this::acceptJars);
        root.setOnDragDropped(this::dropJars);

        Scene scene = new Scene(new StackPane(root), 520, 460, Color.web("#1e1e24"));
        var css = PluginsWindow.class.getResource(STYLESHEET);
        if (css != null) scene.getStylesheets().add(css.toExternalForm());
        scene.setOnKeyPressed(e -> {
            if (e.isShortcutDown() && e.getCode() == KeyCode.V) pasteJars();
        });
        stage.setTitle(TITLE);
        stage.setScene(scene);
        if (owner != null) {
            stage.initOwner(owner);
            if (owner instanceof Stage ownerStage) stage.getIcons().setAll(ownerStage.getIcons());
        }
        manager.onChange(this::refresh);
        refresh();
    }

    static void show(Window owner, PluginManager manager) {
        if (open == null) open = new PluginsWindow(owner, manager);
        open.stage.show();
        open.stage.toFront();
    }

    static boolean hasJars(List<File> files) {
        return !jars(files).isEmpty();
    }

    static void installDropped(Window owner, PluginManager manager, List<File> files) {
        List<Path> jars = jars(files);
        if (jars.isEmpty()) return;
        show(owner, manager);
        jars.forEach(open::install);
    }

    private void refresh() {
        list.getChildren().clear();
        if (manager.infos().isEmpty()) list.getChildren().add(hint(EMPTY));
        for (PluginInfo info : manager.infos()) list.getChildren().add(row(info));
    }

    private HBox row(PluginInfo info) {
        Label name = new Label(info.name());
        name.getStyleClass().add("plugins-name");
        Label meta = new Label(meta(info));
        meta.getStyleClass().add("plugins-hint");
        Label description = new Label(info.description());
        description.setWrapText(true);
        description.setMinWidth(0);
        description.getStyleClass().add("plugins-description");
        VBox text = new VBox(3, name, meta, description);
        HBox.setHgrow(text, Priority.ALWAYS);

        ToggleButton toggle = new ToggleButton();
        toggle.getStyleClass().add("btn-toggle");
        toggle.setMinWidth(64);
        boolean on = manager.isEnabled(info.id());
        toggle.setSelected(on);
        toggle.setText(on ? "On" : "Off");
        toggle.setOnAction(e -> manager.setEnabled(info.id(), toggle.isSelected()));

        Button uninstall = new Button("Uninstall");
        uninstall.getStyleClass().add("btn-secondary");
        uninstall.setMinWidth(Region.USE_PREF_SIZE);
        uninstall.setVisible(manager.isInstalled(info.id()));
        uninstall.setManaged(uninstall.isVisible());
        uninstall.setOnAction(e -> uninstall(info));

        HBox row = new HBox(10, text, toggle, uninstall);
        row.setAlignment(Pos.CENTER_LEFT);
        row.getStyleClass().add("plugins-row");
        return row;
    }

    private static String meta(PluginInfo info) {
        String version = info.version().isBlank() ? "" : "v" + info.version();
        String author = info.author().isBlank() ? "" : "by " + info.author();
        return String.join(" ", version, author).trim();
    }

    private void uninstall(PluginInfo info) {
        boolean confirmed = ThemedDialog.confirm(stage, "Uninstall plugin",
                "Uninstall " + info.name() + "? Its file and its saved settings are deleted.",
                "Uninstall", "Cancel");
        if (!confirmed) return;
        manager.uninstall(info.id());
        status.setText(info.name() + " was uninstalled.");
    }

    private void acceptJars(DragEvent event) {
        if (!jars(event.getDragboard().getFiles()).isEmpty()) event.acceptTransferModes(TransferMode.COPY);
        event.consume();
    }

    private void dropJars(DragEvent event) {
        List<Path> jars = jars(event.getDragboard().getFiles());
        event.setDropCompleted(!jars.isEmpty());
        event.consume();
        jars.forEach(this::install);
    }

    private void pasteJars() {
        List<Path> jars = jars(Clipboard.getSystemClipboard().getFiles());
        if (jars.isEmpty()) {
            status.setText("The clipboard has no plugin .jar file.");
            return;
        }
        jars.forEach(this::install);
    }

    private static List<Path> jars(List<File> files) {
        if (files == null) return List.of();
        return files.stream().map(File::toPath)
                .filter(path -> Files.isRegularFile(path) && path.getFileName().toString().toLowerCase().endsWith(".jar"))
                .toList();
    }

    private void install(Path jar) {
        try {
            PluginInfo info = manager.inspect(jar);
            String who = info.author().isBlank() ? "an unknown author" : info.author();
            boolean confirmed = ThemedDialog.confirm(stage, "Install plugin",
                    "Install " + info.name() + (info.version().isBlank() ? "" : " v" + info.version())
                            + " by " + who + "?\n\n" + TRUST_WARNING,
                    "Install", "Cancel");
            if (!confirmed) return;
            PluginInfo installed = manager.install(jar);
            status.setText(installed.name() + " was installed. Turn it on to use it.");
        } catch (PluginException e) {
            status.setText(e.getMessage());
        }
    }

    private void openFolder() {
        Path folder = manager.folder();
        if (folder == null) return;
        Thread opener = new Thread(() -> {
            try {
                Files.createDirectories(folder);
                Desktop.getDesktop().open(folder.toFile());
            } catch (IOException | UnsupportedOperationException e) {
                Platform.runLater(() -> status.setText("The plugins folder is " + folder));
            }
        }, "open-plugins-folder");
        opener.setDaemon(true);
        opener.start();
    }

    private static Label hint(String text) {
        Label label = new Label(text);
        label.setWrapText(true);
        label.getStyleClass().add("plugins-hint");
        return label;
    }
}
