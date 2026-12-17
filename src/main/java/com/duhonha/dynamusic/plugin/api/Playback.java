package com.duhonha.dynamusic.plugin.api;

import java.util.function.Consumer;

public interface Playback {

    NowPlayingInfo nowPlaying();

    void onNowPlayingChanged(Consumer<NowPlayingInfo> listener);

    void togglePlay();

    void next();

    void previous();

    void seek(double fraction);

    double volume();

    void setVolume(double volume);
}
