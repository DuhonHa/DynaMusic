package com.marianocarrizo.dynamusic.audio.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import javax.sound.sampled.AudioFormat;
import org.junit.jupiter.api.Test;

class SpectrumTapTest {

    private static final int RATE = 44100;
    private static final AudioFormat STEREO_16 = PcmFormats.signedLittleEndian(16, RATE, 2);

    private final List<float[]> readings = new ArrayList<>();
    private final List<Double> times = new ArrayList<>();

    private SpectrumTap tap() {
        SpectrumTap tap = new SpectrumTap(STEREO_16);
        tap.setListener((magnitudes, seconds) -> {
            readings.add(magnitudes);
            times.add(seconds);
        });
        return tap;
    }

    private static byte[] sine(double hz, double amplitude, double seconds) {
        int frames = (int) (RATE * seconds);
        byte[] data = new byte[frames * 4];
        for (int i = 0; i < frames; i++) {
            short value = (short) Math.round(amplitude * Short.MAX_VALUE * Math.sin(2 * Math.PI * hz * i / RATE));
            for (int c = 0; c < 2; c++) {
                data[i * 4 + c * 2] = (byte) value;
                data[i * 4 + c * 2 + 1] = (byte) (value >> 8);
            }
        }
        return data;
    }

    @Test
    void aToneLightsUpItsBandAndLeavesOthersAtTheFloor() {
        SpectrumTap tap = tap();
        double bandHz = RATE / 2.0 / SpectrumTap.BANDS;

        tap.accept(sine(10.5 * bandHz, 0.8, 0.5), (int) (RATE * 0.5) * 4);
        tap.deliverUpTo(1.0);

        float[] last = readings.get(readings.size() - 1);
        int loudest = 0;
        for (int b = 1; b < SpectrumTap.BANDS; b++) if (last[b] > last[loudest]) loudest = b;
        assertTrue(Math.abs(loudest - 10.5) <= 1, "loudest band " + loudest);
        assertTrue(last[loudest] > -20, "peak " + last[loudest]);
        assertEquals(SpectrumTap.FLOOR_DB, last[200]);
    }

    @Test
    void readingsComeEveryTwentyFiveMillisecondsOnlyOnceHeard() {
        SpectrumTap tap = tap();
        tap.accept(sine(1000, 0.5, 0.5), (int) (RATE * 0.5) * 4);

        tap.deliverUpTo(0.101);
        int early = readings.size();
        tap.deliverUpTo(0.5);

        assertEquals(4, early);
        assertEquals(19, readings.size());
        assertEquals(0.025, times.get(0), 0.001);
    }

    @Test
    void seekingDropsReadingsNotYetHeard() {
        SpectrumTap tap = tap();
        tap.accept(sine(1000, 0.5, 0.5), (int) (RATE * 0.5) * 4);

        tap.restart(RATE * 10L);
        tap.deliverUpTo(5.0);

        assertEquals(0, readings.size());
    }
}
