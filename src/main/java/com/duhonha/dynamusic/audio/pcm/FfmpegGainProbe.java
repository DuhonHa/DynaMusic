package com.duhonha.dynamusic.audio.pcm;

import com.duhonha.dynamusic.service.FfmpegLocator;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public final class FfmpegGainProbe {

    public static final long TIMEOUT_SECONDS = 60;
    private static final int PROBE_BITS = 16;
    private static final int BUFFER_BYTES = 16 * 1024;

    private FfmpegGainProbe() {}

    public static double measure(File source) throws IOException, InterruptedException {
        String executable = FfmpegLocator.executable().orElseThrow(() -> new IOException("ffmpeg not found"));
        GainMeter meter = new GainMeter(PROBE_BITS, true, false);
        FfmpegProcess.run(arguments(executable, source), TIMEOUT_SECONDS, stdout -> {
            byte[] buffer = new byte[BUFFER_BYTES];
            int read = stdout.read(buffer);
            while (read != -1) {
                meter.accept(buffer, read);
                read = stdout.read(buffer);
            }
        });
        return meter.gain();
    }

    static List<String> arguments(String executable, File source) {
        List<String> command = new ArrayList<>(List.of(executable, "-hide_banner", "-nostdin", "-v", "error"));
        command.addAll(FfmpegInput.localFile(source.getPath()));
        command.addAll(List.of("-map", "0:a:0", "-vn", "-ac", "2", "-ar", "22050", "-f", "s16le", "-"));
        return List.copyOf(command);
    }
}
