package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.service.TrackRelinker;

import java.nio.file.Path;
import java.util.Optional;

final class ScenePaths {

    private final TrackRelinker relinker;
    private final Path baseDir;

    ScenePaths(TrackRelinker relinker, Path baseDir) {
        this.relinker = relinker;
        this.baseDir = baseDir;
    }

    String resolve(String location, MediaTally tally) {
        Optional<Path> found = relinker.resolve(location, baseDir);
        if (found.isPresent()) {
            tally.add(true, null);
            return found.get().toString();
        }
        String absolute = TrackRelinker.absoluteLocation(location, baseDir);
        tally.add(false, leaf(absolute));
        return absolute;
    }

    private static String leaf(String location) {
        int cut = Math.max(location.lastIndexOf('/'), location.lastIndexOf('\\'));
        return location.substring(cut + 1);
    }
}
