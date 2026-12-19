package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.tags.TrackTags;

import java.io.File;
import java.util.Optional;

final class FolderTrackText {

    static final String SEPARATOR = " · ";

    private FolderTrackText() {
    }

    static String label(File file, Optional<TrackTags> tags) {
        String title = title(tags);
        if (title.isEmpty()) return file.getName();
        int number = tags.map(TrackTags::trackNumber).orElse(0);
        return number > 0 ? number + SEPARATOR + title : title;
    }

    static String title(Optional<TrackTags> tags) {
        return tags.map(TrackTags::title).orElse("");
    }
}
