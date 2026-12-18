package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.service.M3uPlaylist;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

final class PlaylistExport {

    private static final String FOLDER_NAME = "DynaMusic-export";
    private static final String FALLBACK_NAME = "Playlist";

    private PlaylistExport() {
    }

    static File write(String playlistName, List<PlaylistItem> items) throws IOException {
        Path folder = Files.createDirectories(exportFolder());
        Path target = folder.resolve(fileName(playlistName));
        M3uPlaylist.write(target, items);
        return target.toFile();
    }

    static boolean isExportFile(File file) {
        Path parent = file.getAbsoluteFile().toPath().getParent();
        if (parent == null) return false;
        try {
            return Files.isDirectory(exportFolder()) && Files.isSameFile(parent, exportFolder());
        } catch (IOException e) {
            return false;
        }
    }

    static String fileName(String playlistName) {
        String safe = playlistName == null ? "" : playlistName.replaceAll("[\\\\/:*?\"<>|\\p{Cntrl}]", "_")
                .strip().replaceAll("[. ]+$", "");
        return (safe.isEmpty() ? FALLBACK_NAME : safe) + "." + M3uPlaylist.EXPORT_EXTENSION;
    }

    static File withExtension(File file) {
        return M3uPlaylist.hasPlaylistExtension(file)
                ? file
                : new File(file.getPath() + "." + M3uPlaylist.EXPORT_EXTENSION);
    }

    private static Path exportFolder() {
        return Path.of(System.getProperty("java.io.tmpdir"), FOLDER_NAME).toAbsolutePath().normalize();
    }
}
