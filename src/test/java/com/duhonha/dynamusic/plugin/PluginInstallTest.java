package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.plugin.api.PluginApi;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import javafx.scene.layout.Pane;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginInstallTest {

    @TempDir
    Path dir;

    private final ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread thread = new Thread(r);
        thread.setDaemon(true);
        return thread;
    });

    private static final class Host implements PluginManager.Host {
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
    }

    private static final class Fake implements DynaPlugin {
        private final String id;
        int starts;
        int stops;

        Fake(String id) {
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
        public void start(PluginContext context) {
            starts++;
        }

        @Override
        public void stop() {
            stops++;
        }
    }

    private final List<Fake> loaded = new ArrayList<>();

    private DynaPlugin load(Path jar) throws PluginException {
        Fake fake = new Fake(PluginManifest.read(jar).id());
        loaded.add(fake);
        return fake;
    }

    private Path pluginJar(String file, String id, String name) throws IOException {
        Path jar = dir.resolve("downloads").resolve(file);
        Files.createDirectories(jar.getParent());
        try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry(PluginApi.MANIFEST));
            String json = "{\"id\":\"" + id + "\",\"name\":\"" + name + "\",\"version\":\"1.0\","
                    + "\"author\":\"Tester\",\"api\":1}";
            zip.write(json.getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return jar;
    }

    private Path pluginsFolder() {
        return dir.resolve("plugins");
    }

    private PluginManager manager() {
        PluginLibrary library = new PluginLibrary(pluginsFolder(), this::load);
        return new PluginManager(dir.resolve("plugins.json"), library, List.of(), new Host(), scheduler, 60_000,
                Runnable::run);
    }

    @Test
    void installCopiesTheJarAndListsThePlugin() throws Exception {
        PluginManager manager = manager();
        int[] changes = { 0 };
        manager.onChange(() -> changes[0]++);
        PluginInfo info = manager.install(pluginJar("dice.jar", "dice-roller", "Dice roller"));
        assertEquals("Dice roller", info.name());
        assertEquals("Tester", info.author());
        assertTrue(manager.isInstalled("dice-roller"));
        assertFalse(manager.isEnabled("dice-roller"));
        assertEquals(1, manager.infos().size());
        assertEquals(1, changes[0]);
        try (var files = Files.list(pluginsFolder())) {
            assertEquals(1, files.filter(p -> p.toString().endsWith(".jar")).count());
        }
    }

    @Test
    void installedPluginsComeBackAfterRestart() throws Exception {
        PluginManager first = manager();
        first.install(pluginJar("dice.jar", "dice-roller", "Dice roller"));
        first.setEnabled("dice-roller", true);
        first.flush();
        PluginManager second = manager();
        second.startEnabled();
        assertTrue(second.isInstalled("dice-roller"));
        assertTrue(second.isEnabled("dice-roller"));
    }

    @Test
    void sameIdCannotBeInstalledTwice() throws Exception {
        PluginManager manager = manager();
        manager.install(pluginJar("dice.jar", "dice-roller", "Dice roller"));
        PluginException error = assertThrows(PluginException.class,
                () -> manager.install(pluginJar("dice2.jar", "dice-roller", "Dice roller")));
        assertTrue(error.getMessage().contains("already installed"));
    }

    @Test
    void notAPluginIsRefused() throws Exception {
        Path jar = dir.resolve("plain.jar");
        try (OutputStream out = Files.newOutputStream(jar); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("readme.txt"));
            zip.closeEntry();
        }
        PluginManager manager = manager();
        assertThrows(PluginException.class, () -> manager.install(jar));
        assertTrue(manager.infos().isEmpty());
    }

    @Test
    void uninstallStopsDeletesAndForgetsSettings() throws Exception {
        PluginManager manager = manager();
        manager.install(pluginJar("dice.jar", "dice-roller", "Dice roller"));
        manager.setEnabled("dice-roller", true);
        manager.uninstall("dice-roller");
        assertEquals(1, loaded.get(0).stops);
        assertFalse(manager.isInstalled("dice-roller"));
        assertTrue(manager.infos().isEmpty());
        try (var files = Files.list(pluginsFolder())) {
            assertEquals(0, files.filter(p -> p.toString().endsWith(".jar")).count());
        }
        manager.install(pluginJar("dice.jar", "dice-roller", "Dice roller"));
        assertFalse(manager.isEnabledInConfig("dice-roller"));
    }

    @Test
    void pendingDeletesAreRetriedOnLoad() throws Exception {
        Files.createDirectories(pluginsFolder());
        Path stale = Files.copy(pluginJar("dice.jar", "dice-roller", "Dice roller"),
                pluginsFolder().resolve("dice-roller-1.jar"));
        Files.writeString(pluginsFolder().resolve(PluginLibrary.PENDING), "dice-roller-1.jar\n../escape.jar\n");
        PluginManager manager = manager();
        manager.loadInstalled();
        assertFalse(Files.exists(stale));
        assertTrue(manager.infos().isEmpty());
    }

    @Test
    void newestCopyOfAPluginWins() throws Exception {
        Files.createDirectories(pluginsFolder());
        Files.copy(pluginJar("a.jar", "dice-roller", "Old dice"), pluginsFolder().resolve("dice-roller-1.jar"));
        Files.copy(pluginJar("b.jar", "dice-roller", "New dice"), pluginsFolder().resolve("dice-roller-2.jar"));
        PluginManager manager = manager();
        manager.loadInstalled();
        assertEquals(List.of("New dice"), manager.infos().stream().map(PluginInfo::name).toList());
    }
}
