package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.model.Scene;
import com.duhonha.dynamusic.service.scenefile.SceneExport;
import com.duhonha.dynamusic.service.scenefile.SceneFormat;
import com.duhonha.dynamusic.service.scenefile.SceneImport;
import javafx.application.Platform;
import javafx.stage.Window;

import java.io.File;
import java.io.IOException;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

final class SceneTransfer {

    private final ExecutorService ioExecutor = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "scene-io");
        t.setDaemon(true);
        return t;
    });
    private final SceneBarController.Host host;
    private final Consumer<Scene> onAdded;

    SceneTransfer(SceneBarController.Host host, Consumer<Scene> onAdded) {
        this.host = host;
        this.onAdded = onAdded;
    }

    void importFromDialog() {
        List<File> files = SceneFiles.chooseToImport(host.window(), host.session());
        if (files.isEmpty()) return;
        host.saveSession();
        importFiles(files);
    }

    void importFiles(List<File> files) {
        List<File> scenes = files.stream().filter(SceneFormat::isSceneFile).toList();
        if (scenes.isEmpty()) return;
        Optional<Path> root = libraryRoot();
        CompletableFuture.supplyAsync(() -> SceneImport.readAll(scenes, root), ioExecutor)
                .whenComplete((results, error) -> Platform.runLater(() -> {
                    if (error != null) {
                        warn("Couldn't read the scene file: " + error.getMessage());
                        return;
                    }
                    confirm(results);
                }));
    }

    static Optional<File> exportScene(Window owner, SessionConfig session, Scene scene) {
        Optional<File> target = SceneFiles.chooseExportTarget(owner, session, scene.getName());
        if (target.isEmpty()) return target;
        try {
            SceneExport.write(target.get().toPath(), List.of(scene));
        } catch (IOException e) {
            ThemedDialog.inform(owner, SceneFiles.EXPORT_TITLE, "Couldn't export the scene: " + e.getMessage(), null);
            return Optional.empty();
        }
        return target;
    }

    void exportActive() {
        if (exportScene(host.window(), host.session(), host.session().getActiveScene()).isPresent()) {
            host.saveSession();
        }
    }

    private void confirm(List<SceneImport.Result> results) {
        List<SceneImport.Imported> ready = results.stream().flatMap(result -> result.scenes().stream()).toList();
        if (results.isEmpty()) return;
        List<String> names = freeNames(ready);
        String heading = SceneImportSummary.header(ready.size());
        String body = SceneImportSummary.body(results, names);
        if (ready.isEmpty()) {
            ThemedDialog.inform(host.window(), SceneFiles.IMPORT_TITLE, heading, body);
            return;
        }
        if (!ThemedDialog.ask(host.window(), SceneFiles.IMPORT_TITLE, heading, body, "Import", "Cancel")) return;
        Scene first = null;
        for (int i = 0; i < ready.size(); i++) {
            Scene scene = ready.get(i).scene();
            scene.setName(names.get(i));
            host.session().addScene(scene);
            if (first == null) first = scene;
        }
        onAdded.accept(first);
    }

    private List<String> freeNames(List<SceneImport.Imported> ready) {
        List<String> names = new ArrayList<>();
        for (SceneImport.Imported imported : ready) {
            names.add(ImportSummary.freeName(imported.scene().getName(), candidate ->
                    host.session().getScenes().stream().anyMatch(s -> s.getName().equalsIgnoreCase(candidate))
                            || names.stream().anyMatch(candidate::equalsIgnoreCase)));
        }
        return names;
    }

    private Optional<Path> libraryRoot() {
        String root = host.session().getLibraryRoot();
        if (root == null || root.isBlank()) return Optional.empty();
        try {
            return Optional.of(Path.of(root));
        } catch (InvalidPathException e) {
            return Optional.empty();
        }
    }

    private void warn(String message) {
        ThemedDialog.inform(host.window(), SceneFiles.IMPORT_TITLE, message, null);
    }
}
