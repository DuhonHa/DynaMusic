package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.service.TrackLabels;
import com.duhonha.dynamusic.tags.TrackTags;

import java.io.File;
import java.util.Optional;

record PlaylistRow(String title, String album, String section) {

    PlaylistRow(String title, String album) {
        this(title, album, "");
    }

    PlaylistRow inSection(String name) {
        return new PlaylistRow(title, album, name);
    }

    boolean startsSection() {
        return !section.isEmpty();
    }
    static PlaylistRow of(PlaylistItem item, Optional<TrackTags> tags) {
        TrackLabels labels = TrackLabels.of(new File(item.getPath()), tags);
        boolean hasStoredTitle = item.getTitle() != null && !item.getTitle().isBlank();
        return new PlaylistRow(hasStoredTitle ? item.getTitle() : labels.title(), labels.detail());
    }

    static PlaylistRow pending(String text) {
        return new PlaylistRow(text, "");
    }

    boolean hasAlbum() {
        return !album.isEmpty();
    }
}
