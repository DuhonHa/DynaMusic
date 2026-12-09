package com.duhonha.dynamusic.audio.pcm;

import java.util.List;

public final class FfmpegInput {

    static final String LOCAL_PROTOCOLS = "file,pipe";

    private FfmpegInput() {}

    public static List<String> localFile(String path) {
        return List.of("-protocol_whitelist", LOCAL_PROTOCOLS, "-i", path);
    }
}
