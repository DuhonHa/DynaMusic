package com.marianocarrizo.dynamusic.service.playback;

import com.marianocarrizo.dynamusic.audio.AudioPrep;
import com.marianocarrizo.dynamusic.audio.PreparedAudio;
import com.marianocarrizo.dynamusic.audio.UnplayableAudioException;
import com.marianocarrizo.dynamusic.audio.stream.OutputArbiter;
import com.marianocarrizo.dynamusic.audio.stream.PcmStream;
import java.io.File;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;
import java.util.function.BooleanSupplier;
import java.util.function.Function;

/** Every track plays through the streaming engine: prepared first (converted to WAV when needed), then streamed. */
public final class PlaybackRouter {

    private static final int OPEN_THREADS = 2;
    private static final String OPEN_THREAD_NAME = "stream-open";

    private final Function<File, CompletableFuture<PreparedAudio>> prepare;
    private final StreamOpener opener;
    private final Executor background;
    private final Executor fx;

    public PlaybackRouter(Function<File, CompletableFuture<PreparedAudio>> prepare, StreamOpener opener,
            Executor background, Executor fx) {
        this.prepare = prepare;
        this.opener = opener;
        this.background = background;
        this.fx = fx;
    }

    public static PlaybackRouter standard(AudioPrep prep, BooleanSupplier exclusiveEnabled, Executor fx) {
        Executor background = Executors.newFixedThreadPool(OPEN_THREADS, runnable -> {
            Thread thread = new Thread(runnable, OPEN_THREAD_NAME);
            thread.setDaemon(true);
            return thread;
        });
        return new PlaybackRouter(prep::prepare,
                LineStreamOpener.standard(exclusiveEnabled, OutputArbiter.process()), background, fx);
    }

    public CompletableFuture<PlaybackPlan> plan(File file) {
        return prepare.apply(file).thenApplyAsync(this::open, background);
    }

    private PlaybackPlan open(PreparedAudio prepared) {
        File playable = prepared.playable();
        PcmStream stream = opener.open(playable)
                .orElseThrow(() -> new UnplayableAudioException("No audio output can play " + playable.getName()));
        return new StreamingPlan(stream, prepared.gain(), playable, fx);
    }
}