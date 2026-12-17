package com.duhonha.dynamusic.controller;

import java.io.File;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class FileOpener {

    private final BiConsumer<File, String> playNow;
    private final Consumer<File> showFolder;
    private final Consumer<File> revealFile;
    private final Consumer<List<File>> playFolders;
    private final Consumer<List<File>> importPlaylists;

    FileOpener(BiConsumer<File, String> playNow, Consumer<File> showFolder, Consumer<File> revealFile,
               Consumer<List<File>> playFolders, Consumer<List<File>> importPlaylists) {
        this.playNow = playNow;
        this.showFolder = showFolder;
        this.revealFile = revealFile;
        this.playFolders = playFolders;
        this.importPlaylists = importPlaylists;
    }

    void open(List<File> items) {
        OpenIntent intent = OpenIntent.of(items);
        if (!intent.playlists().isEmpty()) importPlaylists.accept(intent.playlists());
        intent.folder().ifPresent(showFolder);
        if (intent.track().isEmpty() && intent.folder().isPresent()) {
            playFolders.accept(items.stream().filter(File::isDirectory).toList());
        }
        intent.track().ifPresent(track -> {
            revealFile.accept(track);
            playNow.accept(track, null);
        });
    }
}
