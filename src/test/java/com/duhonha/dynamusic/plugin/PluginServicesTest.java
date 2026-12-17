package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.AudioLevels;
import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.plugin.api.NowPlayingInfo;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import javafx.scene.control.MenuItem;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginServicesTest {

    @TempDir
    Path dir;

    private final List<Runnable> deferred = new ArrayList<>();

    private static final class Host implements PluginManager.Host {
        final List<Pane> backgrounds = new ArrayList<>();
        final AudioLevels levels = new AudioLevels(0.5, 0.25, 0.1, 0.4, 7, 0.8);
        int shows;
        int movedTo = -1;

        @Override
        public Mood currentMood() {
            return Mood.NORMAL;
        }

        @Override
        public boolean requestMood(Mood mood, boolean startPlaying) {
            return true;
        }

        @Override
        public void attachOverlay(Pane overlay) {
        }

        @Override
        public void detachOverlay(Pane overlay) {
        }

        @Override
        public void attachBackground(Pane background) {
            backgrounds.add(background);
        }

        @Override
        public void detachBackground(Pane background) {
            backgrounds.remove(background);
        }

        @Override
        public void showAmbiance() {
            shows++;
        }

        @Override
        public int screenCount() {
            return 2;
        }

        @Override
        public void moveAmbianceToScreen(int index) {
            movedTo = index;
        }

        @Override
        public AudioLevels audioLevels() {
            return levels;
        }
    }

    private static final class Services implements PluginServices {
        final List<MenuItem> menu = new ArrayList<>();
        final List<String> calls = new ArrayList<>();
        double volume = 0.5;

        @Override
        public NowPlayingInfo nowPlaying() {
            return new NowPlayingInfo("Song", "Artist", "Playlist", true);
        }

        @Override
        public void togglePlay() {
            calls.add("toggle");
        }

        @Override
        public void next() {
            calls.add("next");
        }

        @Override
        public void seek(double fraction) {
            calls.add("seek " + fraction);
        }

        @Override
        public double volume() {
            return volume;
        }

        @Override
        public void setVolume(double level) {
            volume = level;
        }

        @Override
        public void addMenuItem(MenuItem item) {
            menu.add(item);
        }

        @Override
        public void removeMenuItem(MenuItem item) {
            menu.remove(item);
        }
    }

    private static final class Plugin implements DynaPlugin {
        PluginContext context;

        @Override
        public String id() {
            return "p";
        }

        @Override
        public String name() {
            return "P";
        }

        @Override
        public String description() {
            return "";
        }

        @Override
        public void start(PluginContext ctx) {
            context = ctx;
        }

        @Override
        public void stop() {
        }
    }

    private PluginManager manager(Host host, Services services, Plugin plugin) {
        PluginManager manager = new PluginManager(dir.resolve("plugins.json"), null, List.of(plugin), host,
                Executors.newSingleThreadScheduledExecutor(), 60_000, deferred::add);
        manager.setServices(services);
        return manager;
    }

    @Test
    void playbackGoesToTheAppAndIsClamped() {
        Services services = new Services();
        Plugin plugin = new Plugin();
        manager(new Host(), services, plugin).setEnabled("p", true);

        plugin.context.playback().togglePlay();
        plugin.context.playback().next();
        plugin.context.playback().seek(4);
        plugin.context.playback().setVolume(-2);

        assertEquals(List.of("toggle", "next", "seek 1.0"), services.calls);
        assertEquals(0, services.volume);
        assertEquals("Song", plugin.context.playback().nowPlaying().title());
    }

    @Test
    void nowPlayingChangesReachListeners() {
        Plugin plugin = new Plugin();
        PluginManager manager = manager(new Host(), new Services(), plugin);
        manager.setEnabled("p", true);
        List<String> seen = new ArrayList<>();
        plugin.context.playback().onNowPlayingChanged(info -> seen.add(info.title()));

        manager.nowPlayingChanged(new NowPlayingInfo("Next song", "", "", true));

        assertEquals(List.of("Next song"), seen);
    }

    @Test
    void stoppingRemovesMenuItemsBackgroundAndControls() {
        Host host = new Host();
        Services services = new Services();
        Plugin plugin = new Plugin();
        PluginManager manager = manager(host, services, plugin);
        manager.setEnabled("p", true);

        plugin.context.addMenuItem("Do it", () -> { });
        Pane background = plugin.context.ambiance().background();
        background.getChildren().add(new Pane());
        assertSame(background, plugin.context.ambiance().background());
        assertEquals(1, services.menu.size());
        assertEquals(List.of(background), host.backgrounds);

        manager.setEnabled("p", false);

        assertTrue(services.menu.isEmpty());
        assertTrue(host.backgrounds.isEmpty());
        assertTrue(background.getChildren().isEmpty());
    }

    @Test
    void stoppedContextDoesNothing() {
        Host host = new Host();
        Services services = new Services();
        Plugin plugin = new Plugin();
        PluginManager manager = manager(host, services, plugin);
        manager.setEnabled("p", true);
        PluginContext stale = plugin.context;
        manager.setEnabled("p", false);

        stale.playback().togglePlay();
        stale.addMenuItem("Late", () -> { });
        stale.ambiance().show();

        assertTrue(services.calls.isEmpty());
        assertTrue(services.menu.isEmpty());
        assertEquals(0, host.shows);
    }

    @Test
    void ambianceAndAudioComeFromTheHost() {
        Host host = new Host();
        Plugin plugin = new Plugin();
        manager(host, new Services(), plugin).setEnabled("p", true);

        plugin.context.ambiance().moveToScreen(1);

        assertEquals(1, host.movedTo);
        assertEquals(2, plugin.context.ambiance().screenCount());
        assertSame(host.levels, plugin.context.ambiance().audioLevels());
    }

    @Test
    void failingMenuActionTurnsThePluginOff() {
        Services services = new Services();
        Plugin plugin = new Plugin();
        PluginManager manager = manager(new Host(), services, plugin);
        manager.setEnabled("p", true);
        plugin.context.addMenuItem("Crash", () -> {
            throw new IllegalStateException("boom");
        });

        services.menu.get(0).fire();

        assertFalse(manager.isEnabled("p"));
        assertTrue(services.menu.isEmpty());
    }
}
