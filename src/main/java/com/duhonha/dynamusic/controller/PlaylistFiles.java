package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;
import javafx.stage.FileChooser;
import javafx.stage.Window;

import java.io.File;
import java.util.List;
import java.util.Optional;

final class PlaylistFiles {

    static final String IMPORT_TITLE = "Import playlists";
    static final String EXPORT_TITLE = "Export playlist";
    private static final FileChooser.ExtensionFilter PLAYLISTS =
            new FileChooser.ExtensionFilter("Playlists (*.m3u8, *.m3u)", "*.m3u8", "*.m3u");
    private static final FileChooser.ExtensionFilter M3U8 =
            new FileChooser.ExtensionFilter("Playlist (*.m3u8)", "*.m3u8");

    private PlaylistFiles() {
    }

    static List<File> chooseToImport(Window owner, SessionConfig session) {
        FileChooser chooser = chooser(IMPORT_TITLE, session);
        chooser.getExtensionFilters().setAll(PLAYLISTS);
        List<File> files = chooser.showOpenMultipleDialog(owner);
        if (files == null || files.isEmpty()) return List.of();
        remember(session, files.get(0));
        return files;
    }

    static Optional<File> chooseExportTarget(Window owner, SessionConfig session, String playlistName) {
        FileChooser chooser = chooser(EXPORT_TITLE, session);
        chooser.getExtensionFilters().setAll(M3U8);
        chooser.setInitialFileName(PlaylistExport.fileName(playlistName));
        File file = chooser.showSaveDialog(owner);
        if (file == null) return Optional.empty();
        remember(session, file);
        return Optional.of(PlaylistExport.withExtension(file));
    }

    private static FileChooser chooser(String title, SessionConfig session) {
        FileChooser chooser = new FileChooser();
        chooser.setTitle(title);
        initialFolder(session).ifPresent(chooser::setInitialDirectory);
        return chooser;
    }

    static Optional<File> initialFolder(SessionConfig session) {
        for (String path : new String[] {session.getLastPlaylistFolderPath(), session.getLibraryRoot()}) {
            if (path == null || path.isBlank()) continue;
            File folder = new File(path);
            if (folder.isDirectory()) return Optional.of(folder);
        }
        return Optional.empty();
    }

    private static void remember(SessionConfig session, File file) {
        File folder = file.getAbsoluteFile().getParentFile();
        if (folder != null) session.setLastPlaylistFolderPath(folder.getPath());
    }
}
