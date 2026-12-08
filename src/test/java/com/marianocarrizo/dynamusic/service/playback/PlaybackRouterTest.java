package com.marianocarrizo.dynamusic.service.playback;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.marianocarrizo.dynamusic.audio.PreparedAudio;
import com.marianocarrizo.dynamusic.audio.UnplayableAudioException;
import com.marianocarrizo.dynamusic.audio.stream.FakePcmSink;
import com.marianocarrizo.dynamusic.audio.stream.FakePcmSource;
import com.marianocarrizo.dynamusic.audio.stream.PcmFormats;
import com.marianocarrizo.dynamusic.audio.stream.PcmStream;
import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import javax.sound.sampled.AudioFormat;
import org.junit.jupiter.api.Test;

class PlaybackRouterTest {

    private static final AudioFormat FORMAT = PcmFormats.signedLittleEndian(16, 44100, 2);
    private static final double PREPARED_GAIN = 0.5;
    private static final File SONG = new File("song.mp3");
    private static final File CONVERTED = new File("cache/song.wav");

    private final List<File> opened = new ArrayList<>();
    private final FakePcmSource source = new FakePcmSource(FORMAT, new byte[400]);
    private final FakePcmSink sink = new FakePcmSink(FORMAT);
    private StreamOpener opener = file -> {
        opened.add(file);
        return Optional.of(new PcmStream(source, sink));
    };

    private PlaybackRouter router() {
        return new PlaybackRouter(file -> CompletableFuture.completedFuture(new PreparedAudio(CONVERTED, PREPARED_GAIN)),
                file -> opener.open(file), Runnable::run, Runnable::run);
    }

    @Test
    void streamsThePreparedFileWithItsMeasuredGain() {
        StreamingPlan plan = assertInstanceOf(StreamingPlan.class, router().plan(SONG).join());

        assertSame(source, plan.stream().source());
        assertEquals(PREPARED_GAIN, plan.gain());
        assertEquals(Optional.of(CONVERTED), plan.held());
        assertEquals(List.of(CONVERTED), opened);
    }

    @Test
    void failsWhenNoOutputCanPlayIt() {
        opener = file -> Optional.empty();

        CompletionException failure = assertThrows(CompletionException.class, () -> router().plan(SONG).join());

        assertInstanceOf(UnplayableAudioException.class, failure.getCause());
    }

    @Test
    void failsWhenPreparingFails() {
        PlaybackRouter router = new PlaybackRouter(
                file -> CompletableFuture.failedFuture(new UnplayableAudioException("needs ffmpeg")),
                file -> opener.open(file), Runnable::run, Runnable::run);

        assertThrows(CompletionException.class, () -> router.plan(SONG).join());
        assertEquals(List.of(), opened);
    }
}
