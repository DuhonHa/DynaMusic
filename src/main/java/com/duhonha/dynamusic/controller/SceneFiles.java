package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.service.scenefile.SceneFormat;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.List;
import java.util.Optional;

final class SceneFiles {

    static final String IMPORT_TITLE = "Import scenes";
    static final String EXPORT_TITLE = "Export scene";
    private static final FileChooser.ExtensionFilter SCENES =
            new FileChooser.ExtensionFilter("Scenes (*.dynascene.json, *.dynascene)", "*.dynascene.json", "*.dynascene");
    private static final FileChooser.ExtensionFilter EXPORT =
            new FileChooser.ExtensionFilter("Scene (*.dynascene.json)", "*.dynascene.json");

    private SceneFiles() {
    }

    static List<File> chooseToImport(Window owner, SessionConfig session) {
        FileChooser chooser = chooser(IMPORT_TITLE, session);
        chooser.getExtensionFilters().setAll(SCENES);
        List<File> files = chooser.showOpenMultipleDialog(owner);
        if (files == null || files.isEmpty()) return List.of();
        remember(session, files.get(0));
        return files;
    }

    static Optional<File> chooseExportTarget(Window owner, SessionConfig session, String sceneName) {
        FileChooser chooser = chooser(EXPORT_TITLE, session);
        chooser.getExtensionFilters().setAll(EXPORT);
        chooser.setInitialFileName(fileName(sceneName));
        File file = chooser.showSaveDialog(owner);
        if (file == null) return Optional.empty();
        remember(session, file);
        return Optional.of(withExtension(file));
    }

    static String fileName(String sceneName) {
        String safe = sceneName == null ? "" : sceneName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_")
                .strip().replaceAll("[. ]+$", "");
        return (safe.isEmpty() ? "Scene" : safe) + "." + SceneFormat.EXPORT_EXTENSION;
    }

    static File withExtension(File file) {
        return SceneFormat.hasSceneExtension(file)
                ? file
                : new File(file.getPath() + "." + SceneFormat.EXPORT_EXTENSION);
    }

    static Optional<File> initialFolder(SessionConfig session) {
        for (String path : new String[] {session.getLastSceneFolderPath(), session.getLibraryRoot()}) {
            if (path == null || path.isBlank()) continue;
            File folder = new File(path);
            if (folder.isDirectory()) return Optional.of(folder);
        }
        return Optional.empty();
    }

    private static FileChooser chooser(String title, SessionConfig session) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        initialFolder(session).ifPresent(chooser::setInitialDirectory);
        return chooser;
    }

    private static void remember(SessionConfig session, File file) {
        File folder = file.getAbsoluteFile().getParentFile();
        if (folder != null) session.setLastSceneFolderPath(folder.getPath());
    }
}
