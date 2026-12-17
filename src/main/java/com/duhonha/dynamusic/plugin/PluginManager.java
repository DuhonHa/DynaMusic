package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.Ambiance;
import com.duhonha.dynamusic.plugin.api.AudioLevels;
import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.plugin.api.NowPlayingInfo;
import com.duhonha.dynamusic.plugin.api.Playback;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import com.duhonha.dynamusic.service.AppDataFolder;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import javafx.animation.AnimationTimer;
import javafx.application.Platform;
import javafx.scene.control.MenuItem;
import javafx.scene.image.Image;
import javafx.scene.layout.Pane;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;
import java.util.function.Function;

public final class PluginManager {

    public interface Host {
        Mood currentMood();

        boolean requestMood(Mood mood, boolean startPlaying);

        void attachOverlay(Pane overlay);

        void detachOverlay(Pane overlay);

        default void attachBackground(Pane background) {
        }

        default void detachBackground(Pane background) {
        }

        default boolean isAmbianceVisible() {
            return false;
        }

        default void showAmbiance() {
        }

        default void hideAmbiance() {
        }

        default int screenCount() {
            return 1;
        }

        default void moveAmbianceToScreen(int index) {
        }

        default Image snapshotAmbiance() {
            return null;
        }

        default AudioLevels audioLevels() {
            return AudioLevels.SILENT;
        }
    }

    private static final long SAVE_DELAY_MS = 300;

    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private final Path file;
    private final Host host;
    private final Map<String, DynaPlugin> plugins = new LinkedHashMap<>();
    private final Map<String, PluginInfo> infos = new LinkedHashMap<>();
    private final Map<String, Running> running = new LinkedHashMap<>();
    private final Map<String, Pane> controls = new LinkedHashMap<>();
    private final Map<String, Path> jars = new LinkedHashMap<>();
    private final List<Runnable> changeListeners = new ArrayList<>();
    private final PluginLibrary library;
    private boolean loaded;
    private final PluginsFile state;
    private final ScheduledExecutorService writer;
    private final long saveDelayMs;
    private final Consumer<Runnable> deferrer;
    private final Object saveLock = new Object();
    private String pendingJson;
    private ScheduledFuture<?> pendingSave;
    private boolean dispatching;
    private PluginServices services = PluginServices.NONE;
    private AnimationTimer audioPump;

    private static final class Running {
        final DynaPlugin plugin;
        final Pane overlay;
        final List<Consumer<Mood>> listeners = new ArrayList<>();
        final List<Consumer<NowPlayingInfo>> nowPlayingListeners = new ArrayList<>();
        final List<Consumer<AudioLevels>> audioListeners = new ArrayList<>();
        final List<MenuItem> menuItems = new ArrayList<>();
        Pane background;
        boolean disposed;

        Running(DynaPlugin plugin, Pane overlay) {
            this.plugin = plugin;
            this.overlay = overlay;
        }
    }

    public PluginManager(Host host) {
        this(AppDataFolder.child("plugins.json"),
                new PluginLibrary(AppDataFolder.child("plugins"), PluginLoader::load), List.of(), host,
                defaultWriter(), SAVE_DELAY_MS, Platform::runLater);
    }

    PluginManager(Path file, PluginLibrary library, List<DynaPlugin> preloaded, Host host,
                  ScheduledExecutorService writer, long saveDelayMs, Consumer<Runnable> deferrer) {
        this.file = file;
        this.library = library;
        this.host = host;
        this.writer = writer;
        this.saveDelayMs = saveDelayMs;
        this.deferrer = deferrer;
        for (DynaPlugin plugin : preloaded) register(plugin, null);
        this.state = load();
    }

    private static ScheduledExecutorService defaultWriter() {
        return Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "plugin-settings-writer");
            thread.setDaemon(true);
            return thread;
        });
    }

    private boolean register(DynaPlugin plugin, PluginLibrary.Installed installed) {
        try {
            String id = plugin.id();
            if (id == null || id.isBlank() || plugins.containsKey(id)) return false;
            PluginInfo info = installed != null ? installed.manifest().info() : infoOf(plugin, id);
            plugins.put(id, plugin);
            controls.put(id, new VBox());
            infos.put(id, info);
            if (installed != null) jars.put(id, installed.jar());
            return true;
        } catch (Exception | LinkageError e) {
            System.err.println("Plugin rejected: " + e);
            return false;
        }
    }

    private static PluginInfo infoOf(DynaPlugin plugin, String id) {
        String name = plugin.name();
        String description = plugin.description();
        return new PluginInfo(id, name == null ? id : name, description == null ? "" : description, "", "");
    }

    public void loadInstalled() {
        if (library == null || loaded) return;
        loaded = true;
        for (PluginLibrary.Installed installed : library.loadAll()) register(installed.plugin(), installed);
        changed();
    }

    public PluginInfo inspect(Path jar) throws PluginException {
        return PluginManifest.read(jar).info();
    }

    public PluginInfo install(Path jar) throws PluginException {
        if (library == null) throw new PluginException("Plugins can't be installed here.");
        PluginLibrary.Installed installed = library.install(jar, plugins::containsKey);
        if (!register(installed.plugin(), installed)) {
            library.remove(installed.jar());
            throw new PluginException("The plugin couldn't be registered.");
        }
        changed();
        return installed.manifest().info();
    }

    public void uninstall(String id) {
        if (!plugins.containsKey(id)) return;
        teardown(id);
        plugins.remove(id);
        infos.remove(id);
        controls.remove(id);
        state.plugins.remove(id);
        save();
        Path jar = jars.remove(id);
        if (jar != null && library != null) library.remove(jar);
        changed();
    }

    public boolean isInstalled(String id) {
        return jars.containsKey(id);
    }

    public Path folder() {
        return library == null ? null : library.folder();
    }

    public void onChange(Runnable listener) {
        if (listener != null) changeListeners.add(listener);
    }

    private void changed() {
        for (Runnable listener : new ArrayList<>(changeListeners)) listener.run();
    }

    public List<PluginInfo> infos() {
        return List.copyOf(infos.values());
    }

    public Pane controls(String id) {
        return controls.get(id);
    }

    public boolean isEnabled(String id) {
        return running.containsKey(id);
    }

    public boolean isEnabledInConfig(String id) {
        PluginEntry entry = state.plugins.get(id);
        return entry != null && entry.enabled;
    }

    public void startEnabled() {
        loadInstalled();
        for (String id : new ArrayList<>(plugins.keySet())) {
            if (isEnabledInConfig(id) && !running.containsKey(id)) launch(id);
        }
    }

    public boolean setEnabled(String id, boolean enabled) {
        if (!plugins.containsKey(id)) return false;
        if (enabled) {
            if (running.containsKey(id)) return true;
            entry(id).enabled = true;
            save();
            launch(id);
        } else {
            entry(id).enabled = false;
            save();
            teardown(id);
        }
        changed();
        return running.containsKey(id);
    }

    public void setServices(PluginServices services) {
        this.services = services == null ? PluginServices.NONE : services;
    }

    public void moodChanged(Mood mood) {
        dispatch("mood listener", r -> r.listeners, mood);
    }

    public void nowPlayingChanged(NowPlayingInfo info) {
        dispatch("now playing listener", r -> r.nowPlayingListeners, info);
    }

    void audioFrame(AudioLevels levels) {
        dispatch("audio listener", r -> r.audioListeners, levels);
    }

    private <T> void dispatch(String phase, Function<Running, List<Consumer<T>>> lists, T value) {
        if (dispatching) {
            deferrer.accept(() -> dispatch(phase, lists, value));
            return;
        }
        dispatching = true;
        try {
            for (String id : new ArrayList<>(running.keySet())) {
                Running r = running.get(id);
                if (r == null) continue;
                for (Consumer<T> listener : new ArrayList<>(lists.apply(r))) {
                    try {
                        listener.accept(value);
                    } catch (Exception | LinkageError e) {
                        fault(id, phase, e);
                        break;
                    }
                }
            }
        } finally {
            dispatching = false;
        }
    }

    private void updateAudioPump() {
        boolean wanted = running.values().stream().anyMatch(r -> !r.audioListeners.isEmpty());
        if (wanted && audioPump == null) {
            audioPump = new AnimationTimer() {
                @Override
                public void handle(long now) {
                    audioFrame(host.audioLevels());
                }
            };
            audioPump.start();
        } else if (!wanted && audioPump != null) {
            audioPump.stop();
            audioPump = null;
        }
    }

    public void shutdown() {
        for (String id : new ArrayList<>(running.keySet())) teardown(id);
        flush();
        writer.shutdown();
    }

    public void flush() {
        synchronized (saveLock) {
            if (pendingSave != null) pendingSave.cancel(false);
            pendingSave = null;
        }
        writePending();
    }

    private void launch(String id) {
        DynaPlugin plugin = plugins.get(id);
        Pane overlay = new Pane();
        overlay.setPickOnBounds(false);
        Running r = new Running(plugin, overlay);
        running.put(id, r);
        try {
            host.attachOverlay(overlay);
            plugin.start(new Context(id, r));
        } catch (Exception | LinkageError e) {
            fault(id, "start", e);
        }
    }

    private void teardown(String id) {
        Running r = running.remove(id);
        if (r == null) return;
        r.disposed = true;
        try {
            r.plugin.stop();
        } catch (Exception | LinkageError e) {
            System.err.println("Plugin " + id + " failed in stop: " + e);
        }
        r.listeners.clear();
        r.nowPlayingListeners.clear();
        boolean listenedToAudio = !r.audioListeners.isEmpty();
        r.audioListeners.clear();
        if (listenedToAudio) updateAudioPump();
        for (MenuItem item : r.menuItems) services.removeMenuItem(item);
        r.menuItems.clear();
        try {
            host.detachOverlay(r.overlay);
            if (r.background != null) host.detachBackground(r.background);
        } catch (Exception e) {
            System.err.println("Plugin " + id + " overlay detach failed: " + e);
        }
        r.overlay.getChildren().clear();
        if (r.background != null) r.background.getChildren().clear();
        controls.get(id).getChildren().clear();
    }

    private void fault(String id, String phase, Throwable error) {
        System.err.println("Plugin " + id + " failed in " + phase + " and was disabled: " + error);
        teardown(id);
        entry(id).enabled = false;
        save();
        changed();
    }

    private PluginEntry entry(String id) {
        PluginEntry entry = state.plugins.computeIfAbsent(id, k -> new PluginEntry());
        if (entry.settings == null) entry.settings = new JsonObject();
        return entry;
    }

    private PluginsFile load() {
        if (Files.exists(file)) {
            try (Reader reader = Files.newBufferedReader(file)) {
                PluginsFile loaded = gson.fromJson(reader, PluginsFile.class);
                if (loaded != null && loaded.plugins != null) return loaded;
            } catch (Exception e) {
                System.err.println("Could not read plugin settings: " + e.getMessage());
            }
        }
        return new PluginsFile();
    }

    private void save() {
        String json = gson.toJson(state);
        synchronized (saveLock) {
            pendingJson = json;
            if (pendingSave != null) pendingSave.cancel(false);
            try {
                pendingSave = writer.schedule(this::writePending, saveDelayMs, TimeUnit.MILLISECONDS);
            } catch (RuntimeException e) {
                pendingSave = null;
            }
        }
    }

    private synchronized void writePending() {
        String json;
        synchronized (saveLock) {
            json = pendingJson;
            pendingJson = null;
        }
        if (json == null) return;
        try {
            Path parent = file.toAbsolutePath().getParent();
            if (parent != null) Files.createDirectories(parent);
            Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer out = Files.newBufferedWriter(tmp)) {
                out.write(json);
            }
            try {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            System.err.println("Could not save plugin settings: " + e.getMessage());
        }
    }

    private final class Context implements PluginContext {

        private final String id;
        private final Running running;

        Context(String id, Running running) {
            this.id = id;
            this.running = running;
        }

        @Override
        public Pane overlay() {
            return running.overlay;
        }

        @Override
        public Pane controls() {
            return controls.get(id);
        }

        @Override
        public Mood currentMood() {
            return host.currentMood();
        }

        @Override
        public void onMoodChanged(Consumer<Mood> listener) {
            if (listener != null && !running.disposed) running.listeners.add(listener);
        }

        @Override
        public boolean requestMood(Mood mood, boolean startPlaying) {
            if (mood == null || running.disposed) return false;
            if (dispatching) {
                deferrer.accept(() -> {
                    if (!running.disposed) host.requestMood(mood, startPlaying);
                });
                return false;
            }
            return host.requestMood(mood, startPlaying);
        }

        @Override
        public JsonObject settings() {
            return entry(id).settings;
        }

        @Override
        public void saveSettings() {
            save();
        }

        @Override
        public Playback playback() {
            return playback;
        }

        @Override
        public Ambiance ambiance() {
            return ambiance;
        }

        @Override
        public void addMenuItem(String label, Runnable action) {
            if (running.disposed || label == null || action == null) return;
            MenuItem item = new MenuItem(label);
            item.setOnAction(e -> {
                try {
                    action.run();
                } catch (Exception | LinkageError error) {
                    fault(id, "menu item", error);
                }
            });
            running.menuItems.add(item);
            services.addMenuItem(item);
        }

        @Override
        public Window mainWindow() {
            return services.mainWindow();
        }

        private final Playback playback = new Playback() {
            @Override
            public NowPlayingInfo nowPlaying() {
                return services.nowPlaying();
            }

            @Override
            public void onNowPlayingChanged(Consumer<NowPlayingInfo> listener) {
                if (listener != null && !running.disposed) running.nowPlayingListeners.add(listener);
            }

            @Override
            public void togglePlay() {
                if (!running.disposed) services.togglePlay();
            }

            @Override
            public void next() {
                if (!running.disposed) services.next();
            }

            @Override
            public void previous() {
                if (!running.disposed) services.previous();
            }

            @Override
            public void seek(double fraction) {
                if (!running.disposed) services.seek(Math.max(0, Math.min(1, fraction)));
            }

            @Override
            public double volume() {
                return services.volume();
            }

            @Override
            public void setVolume(double volume) {
                if (!running.disposed) services.setVolume(Math.max(0, Math.min(1, volume)));
            }
        };

        private final Ambiance ambiance = new Ambiance() {
            @Override
            public Pane background() {
                if (running.background == null && !running.disposed) {
                    running.background = new Pane();
                    running.background.setMouseTransparent(true);
                    host.attachBackground(running.background);
                }
                return running.background;
            }

            @Override
            public boolean isVisible() {
                return host.isAmbianceVisible();
            }

            @Override
            public void show() {
                if (!running.disposed) host.showAmbiance();
            }

            @Override
            public void hide() {
                if (!running.disposed) host.hideAmbiance();
            }

            @Override
            public int screenCount() {
                return host.screenCount();
            }

            @Override
            public void moveToScreen(int index) {
                if (!running.disposed) host.moveAmbianceToScreen(index);
            }

            @Override
            public Image snapshot() {
                return host.snapshotAmbiance();
            }

            @Override
            public AudioLevels audioLevels() {
                return host.audioLevels();
            }

            @Override
            public void onAudioFrame(Consumer<AudioLevels> listener) {
                if (listener == null || running.disposed) return;
                running.audioListeners.add(listener);
                updateAudioPump();
            }
        };
    }
}
