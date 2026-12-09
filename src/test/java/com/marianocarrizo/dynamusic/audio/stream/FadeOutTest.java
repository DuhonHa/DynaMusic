package com.marianocarrizo.dynamusic.audio.stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

class FadeOutTest {

    private static final SampleWidth WIDTH = SampleWidth.BITS_16;
    private static final int CHANNELS = 2;
    private static final int FRAME_BYTES = 4;

    private static byte[] constant(int value, int frames) {
        int[] samples = new int[frames * CHANNELS];
        Arrays.fill(samples, value);
        return PcmBytes.pack(WIDTH, samples);
    }

    @Test
    void headFadesToSilenceAndKeepsOnlyTheRamp() {
        byte[] block = constant(10_000, 100);

        int kept = FadeOut.head(block, block.length, WIDTH, CHANNELS, 40);

        int[] out = PcmBytes.unpack(WIDTH, block, kept);
        assertEquals(40 * FRAME_BYTES, kept);
        assertTrue(out[0] > 9_700);
        assertEquals(out[0], out[1]);
        assertEquals(0, out[out.length - 1]);
        assertEquals(0, out[out.length - 2]);
    }

    @Test
    void headKeepsTheWholeBlockWhenShorterThanTheRamp() {
        byte[] block = constant(10_000, 10);

        int kept = FadeOut.head(block, block.length, WIDTH, CHANNELS, 40);

        int[] out = PcmBytes.unpack(WIDTH, block, kept);
        assertEquals(block.length, kept);
        assertEquals(0, out[out.length - 1]);
    }

    @Test
    void tailLeavesTheStartAndEndsInSilence() {
        byte[] block = constant(10_000, 100);

        FadeOut.tail(block, block.length, WIDTH, CHANNELS, 40);

        int[] out = PcmBytes.unpack(WIDTH, block);
        assertEquals(10_000, out[0]);
        assertEquals(10_000, out[59 * CHANNELS]);
        assertTrue(out[60 * CHANNELS] > 9_700);
        assertTrue(out[80 * CHANNELS] < 5_100 && out[80 * CHANNELS] > 4_700);
        assertEquals(0, out[out.length - 1]);
    }

    @Test
    void fadeWorksOnNegativeTwentyFourBitSamples() {
        int[] samples = new int[40 * CHANNELS];
        Arrays.fill(samples, -4_000_000);
        byte[] block = PcmBytes.pack(SampleWidth.BITS_24, samples);

        FadeOut.tail(block, block.length, SampleWidth.BITS_24, CHANNELS, 20);

        int[] out = PcmBytes.unpack(SampleWidth.BITS_24, block);
        assertEquals(-4_000_000, out[0]);
        assertEquals(0, out[out.length - 1]);
    }
}
