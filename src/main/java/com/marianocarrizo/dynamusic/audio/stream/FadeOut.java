package com.marianocarrizo.dynamusic.audio.stream;

final class FadeOut {

    private FadeOut() {
    }

    static int head(byte[] data, int length, SampleWidth width, int channels, int rampFrames) {
        int frameBytes = width.bytes() * channels;
        int ramp = Math.min(length / frameBytes, rampFrames);
        fade(data, 0, ramp, width, channels);
        return ramp * frameBytes;
    }

    static void tail(byte[] data, int length, SampleWidth width, int channels, int rampFrames) {
        int frameBytes = width.bytes() * channels;
        int frames = length / frameBytes;
        int ramp = Math.min(frames, rampFrames);
        fade(data, (frames - ramp) * frameBytes, ramp, width, channels);
    }

    private static void fade(byte[] data, int offset, int ramp, SampleWidth width, int channels) {
        int frameBytes = width.bytes() * channels;
        for (int frame = 0; frame < ramp; frame++) {
            double gain = (double) (ramp - 1 - frame) / ramp;
            int start = offset + frame * frameBytes;
            for (int channel = 0; channel < channels; channel++) {
                int position = start + channel * width.bytes();
                width.write(data, position, width.clamp(Math.round(width.read(data, position) * gain)));
            }
        }
    }
}
