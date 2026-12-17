package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.audio.AudioFormat;
import com.duhonha.dynamusic.tags.CoverReader;
import com.duhonha.dynamusic.tags.TagFormat;
import javafx.application.Platform;
import javafx.scene.image.Image;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;

public final class CoverArtLoader {

    private static final int DEFAULT_DECODE_PIXELS = 112;
    private static final int CACHE_SIZE = 32;

    private final ExecutorService io = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "cover-art");
        t.setDaemon(true);
        return t;
    });
    private final LoadSequence requests = new LoadSequence();
    private final int decodePixels;
    private final Map<File, Optional<Image>> folderCovers = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<File, Optional<Image>> eldest) {
            return size() > CACHE_SIZE;
        }
    };

    public CoverArtLoader() {
        this(DEFAULT_DECODE_PIXELS);
    }

    public CoverArtLoader(int decodePixels) {
        this.decodePixels = decodePixels;
    }

    public void load(File track, Consumer<Optional<Image>> onResult) {
        final int request = requests.begin();
        if (track == null) {
            onResult.accept(Optional.empty());
            return;
        }
        TagFormat format = AudioFormat.tagFormatOf(track);
        CoverRequest pending = new CoverRequest(request, format != TagFormat.NONE, onResult);
        showFolderCover(track.getAbsoluteFile().getParentFile(), pending);
        if (format != TagFormat.NONE) readEmbeddedArt(track, format, pending);
    }

    private void showFolderCover(File folder, CoverRequest pending) {
        Optional<Image> cached = folder == null ? Optional.empty() : folderCovers.get(folder);
        if (cached != null) {
            pending.folderFound(cached);
            return;
        }
        io.submit(() -> {
            Optional<File> file = CoverFiles.find(folder);
            Platform.runLater(() -> {
                Optional<Image> image = file.map(f -> new Image(f.toURI().toString(), decodePixels, decodePixels,
                        true, true, true));
                if (folder != null) folderCovers.put(folder, image);
                pending.folderFound(image);
            });
        });
    }

    private void readEmbeddedArt(File track, TagFormat format, CoverRequest pending) {
        io.submit(() -> {
            Optional<Image> image = Optional.empty();
            try {
                image = CoverReader.read(track, format).map(this::decode).filter(decoded -> !decoded.isError());
            } finally {
                Optional<Image> found = image;
                Platform.runLater(() -> pending.embeddedFound(found));
            }
        });
    }

    private Image decode(byte[] bytes) {
        return new Image(new ByteArrayInputStream(bytes), decodePixels, decodePixels, true, true);
    }

    private final class CoverRequest {

        private final int ticket;
        private final Consumer<Optional<Image>> onResult;
        private boolean embeddedPending;
        private boolean embeddedShown = false;
        private Optional<Image> folderCover;

        CoverRequest(int ticket, boolean embeddedPending, Consumer<Optional<Image>> onResult) {
            this.ticket = ticket;
            this.embeddedPending = embeddedPending;
            this.onResult = onResult;
        }

        void folderFound(Optional<Image> image) {
            folderCover = image;
            if (!requests.isCurrent(ticket) || embeddedShown) return;
            if (image.isPresent() || !embeddedPending) onResult.accept(image);
        }

        void embeddedFound(Optional<Image> image) {
            embeddedPending = false;
            if (!requests.isCurrent(ticket)) return;
            if (image.isPresent()) {
                embeddedShown = true;
                onResult.accept(image);
            } else if (folderCover != null && folderCover.isEmpty()) {
                onResult.accept(folderCover);
            }
        }
    }
}
