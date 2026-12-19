package com.duhonha.dynamusic.tags;

import java.io.File;
import java.util.Collection;
import java.util.OptionalLong;
import java.util.concurrent.Executor;

public final class TrackLengthStore {

    private static final String WORKER_NAME = "track-lengths";

    private final BackgroundFileCache<Long> cache;

    public TrackLengthStore(Executor notifier) {
        TrackLengthReader reader = TrackLengthReader.withFfmpeg();
        this.cache = BackgroundFileCache.onBackgroundThread(WORKER_NAME, reader::millis, notifier);
    }

    TrackLengthStore(Executor worker, Executor notifier) {
        this.cache = new BackgroundFileCache<>(TrackLengthReader.withFfmpeg()::millis, worker, notifier);
    }

    public OptionalLong peek(File file) {
        return cache.peek(file).filter(millis -> millis > 0).map(OptionalLong::of).orElse(OptionalLong.empty());
    }

    public void request(Collection<File> files) {
        cache.request(files);
    }

    public void onLoaded(Runnable listener) {
        cache.onLoaded(listener);
    }
}
