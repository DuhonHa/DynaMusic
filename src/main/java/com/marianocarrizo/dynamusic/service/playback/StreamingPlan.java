package com.marianocarrizo.dynamusic.service.playback;

import com.marianocarrizo.dynamusic.audio.stream.PcmStream;
import java.io.File;
import java.util.Optional;
import java.util.concurrent.Executor;

public record StreamingPlan(PcmStream stream, double gain, File playable, Executor fx) implements PlaybackPlan {

    @Override
    public Playback open() {
        try {
            return new StreamingPlayback(stream.source(), stream.sink(), fx);
        } catch (RuntimeException failure) {
            stream.close();
            throw failure;
        }
    }

    @Override
    public Optional<File> held() {
        return Optional.ofNullable(playable);
    }

    @Override
    public void discard() {
        stream.close();
    }
}