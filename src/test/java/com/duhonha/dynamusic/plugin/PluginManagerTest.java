package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.function.Consumer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginManagerTest {

    @TempDir
    Path dir;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r);
        thread.setDaemon(true);
        return thread;
    });
    private final List<Runnable> deferred = new ArrayList<>();

    private static class StubHost implements PluginManager.Host {
        final List<Pane> attached = new ArrayList<>();
        final List<Mood> requested = new ArrayList<>();
        final List<Boolean> startPlaying = new ArrayList<>();
        boolean accept = true;

        @Override
        public Mood currentMood() {
            return Mood.NORMAL;
        }

        @Override
        public boolean requestMood(Mood mood, boolean start) {
            requested.add(mood);
            startPlaying.add(start);
            return accept;
        }

        @Override
        public void attachOverlay(Pane overlay) {
            attached.add(overlay);
        }

        @Override
        public void detachOverlay(Pane overlay) {
            attached.remove(overlay);
        }
    }

    private static class FakePlugin implements DynaPlugin {
        final String id;
        int starts;
        int stops;
        PluginContext context;
        boolean failOnStart;
        boolean failOnStop;

        FakePlugin(String id) {
            this.id = id;
        }

        @Override
        public String id() {
            return id;
        }

        @Override
        public String name() {
            return id;
        }

        @Override
        public String description() {
            return "";
        }

        @Override
        public void start(PluginContext ctx) {
            starts++;
            context = ctx;
            if (failOnStart) throw new IllegalStateException("boom");
        }

        @Override
        public void stop() {
            stops++;
            if (failOnStop) throw new IllegalStateException("boom");
        }
    }

    private PluginManager manager(StubHost host, DynaPlugin... plugins) {
        return new PluginManager(dir.resolve("plugins.json"), null, List.of(plugins), host, scheduler, 60_000, deferred::add);
    }

    @Test
    void pluginsAreDisabledByDefault() {
        FakePlugin plugin = new FakePlugin("a");
        PluginManager manager = manager(new StubHost(), plugin);
        manager.startEnabled();
        assertFalse(manager.isEnabled("a"));
        assertEquals(0, plugin.starts);
    }

    @Test
    void failingStartDisablesOnlyThatPlugin() {
        FakePlugin bad = new FakePlugin("bad");
        bad.failOnStart = true;
        FakePlugin good = new FakePlugin("good");
        StubHost host = new StubHost();
        PluginManager manager = manager(host, bad, good);

        assertFalse(manager.setEnabled("bad", true));
        assertTrue(manager.setEnabled("good", true));

        assertFalse(manager.isEnabled("bad"));
        assertFalse(manager.isEnabledInConfig("bad"));
        assertTrue(manager.isEnabled("good"));
        assertEquals(1, host.attached.size());
        assertEquals(1, bad.stops);
    }

    @Test
    void failingMoodListenerDisablesThatPlugin() {
        FakePlugin bad = new FakePlugin("bad");
        FakePlugin good = new FakePlugin("good");
        List<Mood> seen = new ArrayList<>();
        PluginManager manager = manager(new StubHost(), bad, good);
        manager.setEnabled("bad", true);
        manager.setEnabled("good", true);
        bad.context.onMoodChanged((Consumer<Mood>) m -> {
            throw new IllegalStateException("boom");
        });
        good.context.onMoodChanged(seen::add);

        manager.moodChanged(Mood.RAGED);

        assertFalse(manager.isEnabled("bad"));
        assertTrue(manager.isEnabled("good"));
        assertEquals(List.of(Mood.RAGED), seen);
    }

    @Test
    void failingStopStillDisables() {
        FakePlugin plugin = new FakePlugin("a");
        plugin.failOnStop = true;
        StubHost host = new StubHost();
        PluginManager manager = manager(host, plugin);
        manager.setEnabled("a", true);
        assertFalse(manager.setEnabled("a", false));
        assertTrue(host.attached.isEmpty());
    }

    @Test
    void requestMoodReachesHost() {
        FakePlugin plugin = new FakePlugin("a");
        StubHost host = new StubHost();
        PluginManager manager = manager(host, plugin);
        manager.setEnabled("a", true);
        plugin.context.requestMood(Mood.RAGED);
        assertEquals(List.of(Mood.RAGED), host.requested);
        plugin.context.requestMood(Mood.NORMAL, false);
        assertEquals(List.of(Mood.RAGED, Mood.NORMAL), host.requested);
        assertEquals(List.of(true, false), host.startPlaying);
    }

    @Test
    void controlsPaneIsStableAndClearedOnDisable() {
        FakePlugin plugin = new FakePlugin("a");
        PluginManager manager = manager(new StubHost(), plugin);
        Pane controls = manager.controls("a");
        manager.setEnabled("a", true);
        assertSame(controls, plugin.context.controls());
        controls.getChildren().add(new Pane());
        manager.setEnabled("a", false);
        assertTrue(controls.getChildren().isEmpty());
        assertNull(manager.controls("missing"));
    }

    @Test
    void enabledFlagAndSettingsSurviveReload() {
        FakePlugin first = new FakePlugin("a");
        PluginManager manager = manager(new StubHost(), first);
        manager.setEnabled("a", true);
        first.context.settings().addProperty("name", "Dragon");
        first.context.saveSettings();
        manager.flush();

        FakePlugin second = new FakePlugin("a");
        PluginManager reloaded = manager(new StubHost(), second);
        assertTrue(reloaded.isEnabledInConfig("a"));
        reloaded.startEnabled();

        assertTrue(reloaded.isEnabled("a"));
        assertEquals("Dragon", second.context.settings().get("name").getAsString());
    }

    @Test
    void disabledStateSurvivesReload() {
        FakePlugin first = new FakePlugin("a");
        PluginManager manager = manager(new StubHost(), first);
        manager.setEnabled("a", true);
        manager.setEnabled("a", false);
        manager.flush();

        PluginManager reloaded = manager(new StubHost(), new FakePlugin("a"));
        assertFalse(reloaded.isEnabledInConfig("a"));
    }

    @Test
    void faultedPluginStaysDisabledAfterReload() {
        FakePlugin bad = new FakePlugin("a");
        bad.failOnStart = true;
        PluginManager faulty = manager(new StubHost(), bad);
        faulty.setEnabled("a", true);
        faulty.flush();

        FakePlugin again = new FakePlugin("a");
        PluginManager reloaded = manager(new StubHost(), again);
        reloaded.startEnabled();
        assertEquals(0, again.starts);
    }

    @Test
    void rejectedRequestIsReportedToPlugin() {
        FakePlugin plugin = new FakePlugin("a");
        StubHost host = new StubHost();
        host.accept = false;
        PluginManager manager = manager(host, plugin);
        manager.setEnabled("a", true);
        assertFalse(plugin.context.requestMood(Mood.RAGED));
        host.accept = true;
        assertTrue(plugin.context.requestMood(Mood.RAGED));
    }

    @Test
    void requestFromInsideMoodListenerIsDeferred() {
        FakePlugin plugin = new FakePlugin("a");
        StubHost host = new StubHost();
        PluginManager manager = manager(host, plugin);
        manager.setEnabled("a", true);
        plugin.context.onMoodChanged(m -> plugin.context.requestMood(Mood.ADVANTAGE));

        manager.moodChanged(Mood.NORMAL);

        assertTrue(host.requested.isEmpty());
        assertEquals(1, deferred.size());
        deferred.get(0).run();
        assertEquals(List.of(Mood.ADVANTAGE), host.requested);
    }

    @Test
    void failingAttachOverlayFaultsPlugin() {
        FakePlugin plugin = new FakePlugin("a");
        StubHost host = new StubHost() {
            @Override
            public void attachOverlay(Pane overlay) {
                throw new IllegalStateException("boom");
            }
        };
        PluginManager manager = manager(host, plugin);
        assertFalse(manager.setEnabled("a", true));
        assertFalse(manager.isEnabledInConfig("a"));
        assertEquals(0, plugin.starts);
    }

    @Test
    void saveIsDebouncedUntilFlush() {
        FakePlugin plugin = new FakePlugin("a");
        PluginManager manager = manager(new StubHost(), plugin);
        manager.setEnabled("a", true);
        plugin.context.settings().addProperty("n", 1);
        plugin.context.saveSettings();
        plugin.context.settings().addProperty("n", 2);
        plugin.context.saveSettings();
        assertFalse(java.nio.file.Files.exists(dir.resolve("plugins.json")));

        manager.flush();

        FakePlugin again = new FakePlugin("a");
        PluginManager reloaded = manager(new StubHost(), again);
        reloaded.startEnabled();
        assertEquals(2, again.context.settings().get("n").getAsInt());
    }
}
