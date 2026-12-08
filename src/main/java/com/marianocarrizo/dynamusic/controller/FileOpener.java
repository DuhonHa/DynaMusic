package com.marianocarrizo.dynamusic.controller;

import java.io.File;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

final class FileOpener {

    private final BiConsumer<File, String> playNow;
    private final Consumer<File> showFolder;
    private final Consumer<File> revealFile;
    private final Consumer<List<File>> playFolders;

    FileOpener(BiConsumer<File, String> playNow, Consumer<File> showFolder, Consumer<File> revealFile,
               Consumer<List<File>> playFolders) {
        this.playNow = playNow;
        this.showFolder = showFolder;
        this.revealFile = revealFile;
        this.playFolders = playFolders;
    }

    void open(List<File> items) {
        OpenIntent intent = OpenIntent.of(items);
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
