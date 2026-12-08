package com.marianocarrizo.dynamusic.service.playback;

import java.io.File;
import java.util.Optional;

public sealed interface PlaybackPlan permits StreamingPlan {

    Playback open();

    double gain();

    Optional<File> held();

    void discard();
}