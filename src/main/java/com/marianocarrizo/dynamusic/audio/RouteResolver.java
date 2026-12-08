package com.marianocarrizo.dynamusic.audio;

import com.marianocarrizo.dynamusic.audio.stream.SampleWidth;

import java.io.File;
import java.util.Optional;

/** NATIVE: integer PCM the streaming engine reads as is. Everything else is converted to WAV with ffmpeg. */
public final class RouteResolver {

    public Optional<PlaybackRoute> resolve(File file) {
        return AudioFormat.fromFile(file).map(format -> resolve(file, format));
    }

    private PlaybackRoute resolve(File file, AudioFormat format) {
        if (format.route() != PlaybackRoute.NATIVE) return format.route();
        return PcmProbe.read(file, format).filter(RouteResolver::streamable).isPresent()
                ? PlaybackRoute.NATIVE : PlaybackRoute.FFMPEG;
    }

    private static boolean streamable(PcmProbe.Info info) {
        return !info.floatingPoint() && SampleWidth.isSupported(info.bitsPerSample());
    }
}