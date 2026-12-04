package com.duhonha.dynamusic.library;

import com.duhonha.dynamusic.tags.TrackTags;

public record TrackEntry(String path, long size, long modified, TrackTags tags) {
}
