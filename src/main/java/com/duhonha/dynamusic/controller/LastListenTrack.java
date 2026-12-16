package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.model.NowPlayingSource;

import java.io.File;
import java.util.Objects;
import java.util.Optional;

final class LastListenTrack {

    record Resume(File file, String playlist) { }

    private File file;
    private String playlist;
    private boolean pending;

    void restore(String path, String playlistName) {
        File candidate = path == null || path.isBlank() ? null : new File(path);
        file = candidate != null && candidate.isFile() ? candidate : null;
        playlist = file == null ? null : playlistName;
        pending = file != null;
    }

    boolean remember(NowPlaying now, String playlistName) {
        if (!now.playing() || now.file() == null) return false;
        if (now.source() != NowPlayingSource.PLAYLIST && now.source() != NowPlayingSource.ON_DEMAND) return false;
        String name = now.source() == NowPlayingSource.PLAYLIST ? playlistName : null;
        pending = false;
        if (now.file().equals(file) && Objects.equals(name, playlist)) return false;
        file = now.file();
        playlist = name;
        return true;
    }

    Optional<NowPlaying> placeholder() {
        if (!pending) return Optional.empty();
        NowPlayingSource source = playlist == null ? NowPlayingSource.ON_DEMAND : NowPlayingSource.PLAYLIST;
        return Optional.of(new NowPlaying(source, playlist, DisplayNames.trackLabel(file, null), "", file, false));
    }

    Optional<Resume> takePending() {
        if (!pending) return Optional.empty();
        pending = false;
        return Optional.of(new Resume(file, playlist));
    }

    String path() {
        return file == null ? null : file.getPath();
    }

    String playlist() {
        return playlist;
    }
}
