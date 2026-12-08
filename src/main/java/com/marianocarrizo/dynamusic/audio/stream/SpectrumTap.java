package com.marianocarrizo.dynamusic.audio.stream;

import java.util.ArrayDeque;
import java.util.Arrays;
import javax.sound.sampled.AudioFormat;

/**
 * Spectrum of the PCM a stream plays, shaped like the JavaFX audio spectrum the visuals were tuned on:
 * 256 equal-width bands up to Nyquist, in dB, one reading every 25 ms, floored at -75 dB.
 * Readings are computed as blocks are written and handed out only once the output has played them.
 */
public final class SpectrumTap {

    @FunctionalInterface
    public interface Listener {
        void spectrum(float[] magnitudesDb, double seconds);
    }

    public static final int BANDS = 256;
    static final int FFT_SIZE = 2 * BANDS;
    static final double INTERVAL_SECONDS = 0.025;
    static final float FLOOR_DB = -75f;
    private static final int MAX_QUEUED = 400;

    private record Reading(double seconds, float[] magnitudes) {
    }

    private final SampleWidth width;
    private final int channels;
    private final int frameBytes;
    private final double rate;
    private final double fullScale;
    private final int intervalFrames;
    private final double[] window = new double[FFT_SIZE];
    private final double[] cos = new double[FFT_SIZE / 2];
    private final double[] sin = new double[FFT_SIZE / 2];
    private final int[] reversed = new int[FFT_SIZE];
    private final double[] re = new double[FFT_SIZE];
    private final double[] im = new double[FFT_SIZE];
    private final double[] power = new double[BANDS];
    private final ArrayDeque<Reading> queue = new ArrayDeque<>();
    private volatile Listener listener;
    private int chunkFill;
    private int chunks;
    private int intervalFill;
    private long frame;

    public SpectrumTap(AudioFormat format) {
        this.width = SampleWidth.ofBits(format.getSampleSizeInBits());
        this.channels = Math.max(1, format.getChannels());
        this.frameBytes = format.getFrameSize();
        this.rate = format.getSampleRate();
        this.fullScale = width.max() + 1.0;
        this.intervalFrames = Math.max(1, (int) Math.round(rate * INTERVAL_SECONDS));
        int bits = Integer.numberOfTrailingZeros(FFT_SIZE);
        for (int i = 0; i < FFT_SIZE; i++) {
            window[i] = 0.54 - 0.46 * Math.cos(2 * Math.PI * i / (FFT_SIZE - 1));
            reversed[i] = Integer.reverse(i) >>> (Integer.SIZE - bits);
        }
        for (int i = 0; i < FFT_SIZE / 2; i++) {
            cos[i] = Math.cos(-2 * Math.PI * i / FFT_SIZE);
            sin[i] = Math.sin(-2 * Math.PI * i / FFT_SIZE);
        }
    }

    public void setListener(Listener next) {
        listener = next;
    }

    /** Called from the stream thread whenever playback jumps to another source frame. */
    public void restart(long sourceFrame) {
        frame = sourceFrame;
        chunkFill = 0;
        chunks = 0;
        intervalFill = 0;
        Arrays.fill(power, 0);
        queue.clear();
    }

    /** Called from the stream thread with source PCM, before any volume is applied. */
    public void accept(byte[] data, int length) {
        int frames = length / frameBytes;
        if (listener == null) {
            queue.clear();
            frame += frames;
            return;
        }
        int sampleBytes = frameBytes / channels;
        for (int f = 0; f < frames; f++) {
            int offset = f * frameBytes;
            double sum = 0;
            for (int c = 0; c < channels; c++) sum += width.read(data, offset + c * sampleBytes);
            re[reversed[chunkFill]] = sum / channels / fullScale * window[chunkFill];
            if (++chunkFill == FFT_SIZE) addChunk();
            frame++;
            if (++intervalFill >= intervalFrames) emit();
        }
    }

    /** Called from the stream thread with the position the listener can hear now. */
    public void deliverUpTo(double playedSeconds) {
        Listener current = listener;
        while (!queue.isEmpty() && queue.peekFirst().seconds() <= playedSeconds) {
            Reading reading = queue.pollFirst();
            if (current != null) current.spectrum(reading.magnitudes(), reading.seconds());
        }
    }

    private void addChunk() {
        Arrays.fill(im, 0);
        transform();
        double scale = (double) FFT_SIZE * FFT_SIZE;
        for (int b = 0; b < BANDS; b++) power[b] += (re[b] * re[b] + im[b] * im[b]) / scale;
        chunks++;
        chunkFill = 0;
    }

    private void emit() {
        intervalFill = 0;
        if (chunks == 0) return;
        float[] magnitudes = new float[BANDS];
        for (int b = 0; b < BANDS; b++) {
            double mean = power[b] / chunks;
            double db = mean > 0 ? 10 * Math.log10(mean) : FLOOR_DB;
            magnitudes[b] = (float) Math.max(FLOOR_DB, db);
        }
        Arrays.fill(power, 0);
        chunks = 0;
        if (queue.size() == MAX_QUEUED) queue.pollFirst();
        queue.addLast(new Reading(frame / rate, magnitudes));
    }

    private void transform() {
        for (int size = 2; size <= FFT_SIZE; size <<= 1) {
            int half = size >> 1;
            int step = FFT_SIZE / size;
            for (int start = 0; start < FFT_SIZE; start += size) {
                for (int k = 0; k < half; k++) {
                    int even = start + k;
                    int odd = even + half;
                    double tr = cos[k * step] * re[odd] - sin[k * step] * im[odd];
                    double ti = cos[k * step] * im[odd] + sin[k * step] * re[odd];
                    re[odd] = re[even] - tr;
                    im[odd] = im[even] - ti;
                    re[even] += tr;
                    im[even] += ti;
                }
            }
        }
    }
}
