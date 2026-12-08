package com.marianocarrizo.dynamusic.controller;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/** Album titles for a queue taken from several folders: set on the first track of each folder. */
final class FolderSections {

    private FolderSections() {
    }

    static List<String> of(List<File> tracks) {
        boolean severalFolders = tracks.stream().map(File::getParentFile).distinct().count() > 1;
        List<String> titles = new ArrayList<>(tracks.size());
        File previous = null;
        for (File track : tracks) {
            File folder = track.getParentFile();
            boolean starts = severalFolders && folder != null && !Objects.equals(folder, previous);
            titles.add(starts ? folder.getName() : "");
            previous = folder;
        }
        return titles;
    }
}