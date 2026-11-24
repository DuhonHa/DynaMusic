package com.duhonha.dynamusic.service.playback;

import com.duhonha.dynamusic.audio.stream.PcmStream;
import java.io.File;
import java.util.Optional;

@FunctionalInterface
public interface StreamOpener {

    Optional<PcmStream> open(File file);
}
