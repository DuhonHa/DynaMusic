package com.duhonha.dynamusic.library;

import com.duhonha.dynamusic.tags.TrackTags;

import java.nio.file.Path;

public interface TagSource {

    TrackTags read(Path file);
}
