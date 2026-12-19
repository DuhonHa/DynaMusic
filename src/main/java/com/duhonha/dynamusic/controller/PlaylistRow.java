package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.PlaylistItem;
import com.duhonha.dynamusic.service.TrackLabels;
import com.duhonha.dynamusic.tags.TrackTags;

import java.io.File;
import java.util.Optional;
import java.util.OptionalLong;

record PlaylistRow(String title, String album, String section, long millis) {

    private static final long UNKNOWN = -1;

    PlaylistRow(String title, String album) {
        this(title, album, "", UNKNOWN);
    }

    PlaylistRow inSection(String name) {
        return new PlaylistRow(title, album, name, millis);
    }

    boolean startsSection() {
        return !section.isEmpty();
    }

    static PlaylistRow of(PlaylistItem item, Optional<TrackTags> tags) {
        return of(item, tags, OptionalLong.empty());
    }

    static PlaylistRow of(PlaylistItem item, Optional<TrackTags> tags, OptionalLong length) {
        TrackLabels labels = TrackLabels.of(new File(item.getPath()), tags);
        boolean hasStoredTitle = item.getTitle() != null && !item.getTitle().isBlank();
        return new PlaylistRow(hasStoredTitle ? item.getTitle() : labels.title(), labels.detail(), "",
                length.orElse(UNKNOWN));
    }

    static PlaylistRow pending(String text) {
        return new PlaylistRow(text, "");
    }

    boolean hasAlbum() {
        return !album.isEmpty();
    }

    boolean hasLength() {
        return millis > 0;
    }

    String lengthText() {
        return hasLength() ? DurationText.clock(millis) : "";
    }
}
