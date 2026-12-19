package com.duhonha.dynamusic.tags;

import com.duhonha.dynamusic.audio.pcm.FfmpegInput;
import com.duhonha.dynamusic.service.FfmpegLocator;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

final class FfmpegDuration {

    static final long UNKNOWN = FlacStreamInfo.UNKNOWN;

    private static final long TIMEOUT_SECONDS = 10;
    private static final long MILLIS_PER_SECOND = 1000;
    private static final long SECONDS_PER_MINUTE = 60;
    private static final long SECONDS_PER_HOUR = 3600;
    private static final int FRACTION_DIGITS = 3;
    private static final Pattern DURATION = Pattern.compile("Duration:\\s*(\\d+):(\\d{2}):(\\d{2})(?:\\.(\\d+))?");

    private FfmpegDuration() {
    }

    static long millis(File file) {
        Optional<String> executable = FfmpegLocator.executable();
        if (executable.isEmpty()) return UNKNOWN;
        Process process = null;
        try {
            process = new ProcessBuilder(arguments(executable.get(), file)).redirectErrorStream(true).start();
            Process running = process;
            CompletableFuture<String> output = CompletableFuture.supplyAsync(() -> read(running),
                    task -> Thread.ofVirtual().start(task));
            return parse(output.get(TIMEOUT_SECONDS, TimeUnit.SECONDS));
        } catch (IOException | ExecutionException | TimeoutException failed) {
            return UNKNOWN;
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
            return UNKNOWN;
        } finally {
            if (process != null) process.destroyForcibly();
        }
    }

    static List<String> arguments(String executable, File file) {
        List<String> command = new ArrayList<>(List.of(executable, "-hide_banner", "-nostdin"));
        command.addAll(FfmpegInput.localFile(file.getPath()));
        return List.copyOf(command);
    }

    static long parse(String output) {
        if (output == null) return UNKNOWN;
        Matcher matcher = DURATION.matcher(output);
        if (!matcher.find()) return UNKNOWN;
        long seconds = Long.parseLong(matcher.group(1)) * SECONDS_PER_HOUR
                + Long.parseLong(matcher.group(2)) * SECONDS_PER_MINUTE + Long.parseLong(matcher.group(3));
        long millis = seconds * MILLIS_PER_SECOND + fraction(matcher.group(4));
        return millis > 0 ? millis : UNKNOWN;
    }

    private static long fraction(String digits) {
        if (digits == null) return 0;
        String padded = (digits + "000").substring(0, FRACTION_DIGITS);
        return Long.parseLong(padded);
    }

    private static String read(Process process) {
        try {
            return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException closed) {
            return "";
        }
    }
}
