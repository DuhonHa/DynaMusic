package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.service.AudioFileCollector;
import com.duhonha.dynamusic.service.M3uPlaylist;
import com.duhonha.dynamusic.service.scenefile.SceneFormat;

import java.io.File;
import java.util.List;
import java.util.Optional;

record OpenIntent(Optional<File> folder, Optional<File> track, List<File> playlists, List<File> scenes) {

    static OpenIntent of(List<File> items) {
        Optional<File> folder = items.stream().filter(File::isDirectory).findFirst();
        Optional<File> track = items.stream()
                .filter(item -> item.isFile() && AudioFileCollector.isAudioFile(item))
                .findFirst();
        List<File> playlists = items.stream().filter(M3uPlaylist::isPlaylistFile).toList();
        List<File> scenes = items.stream().filter(SceneFormat::isSceneFile).toList();
        return new OpenIntent(folder, track, playlists, scenes);
    }

    boolean isEmpty() {
        return folder.isEmpty() && track.isEmpty() && playlists.isEmpty() && scenes.isEmpty();
    }
}
