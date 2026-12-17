package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.DynaPlugin;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

final class PluginLibrary {

    record Installed(PluginManifest manifest, Path jar, DynaPlugin plugin) {}

    static final String PENDING = "pending-delete.txt";

    private final Path folder;
    private final PluginLoader.Loader loader;

    PluginLibrary(Path folder, PluginLoader.Loader loader) {
        this.folder = folder;
        this.loader = loader;
    }

    Path folder() {
        return folder;
    }

    List<Installed> loadAll() {
        retryPendingDeletes();
        Map<String, Path> newest = new LinkedHashMap<>();
        Map<String, PluginManifest> manifests = new LinkedHashMap<>();
        for (Path jar : jars()) {
            try {
                PluginManifest manifest = PluginManifest.read(jar);
                Path current = newest.get(manifest.id());
                if (current == null || jar.getFileName().toString().compareTo(current.getFileName().toString()) > 0) {
                    newest.put(manifest.id(), jar);
                    manifests.put(manifest.id(), manifest);
                }
            } catch (PluginException e) {
                System.err.println("Skipped plugin " + jar.getFileName() + ": " + e.getMessage());
            }
        }
        List<Installed> loaded = new ArrayList<>();
        for (Map.Entry<String, Path> entry : newest.entrySet()) {
            PluginManifest manifest = manifests.get(entry.getKey());
            try {
                loaded.add(new Installed(manifest, entry.getValue(), checked(manifest, loader.load(entry.getValue()))));
            } catch (PluginException | RuntimeException | LinkageError e) {
                System.err.println("Plugin " + manifest.id() + " was not loaded: " + e.getMessage());
            }
        }
        return loaded;
    }

    Installed install(Path source, Predicate<String> taken) throws PluginException {
        PluginManifest manifest = PluginManifest.read(source);
        if (taken.test(manifest.id())) {
            throw new PluginException(manifest.name() + " is already installed. Uninstall it first to install "
                    + "another version.");
        }
        Path target = folder.resolve(manifest.id() + "-" + System.currentTimeMillis() + ".jar");
        try {
            Files.createDirectories(folder);
            Files.copy(source, target);
        } catch (IOException e) {
            throw new PluginException("The plugin couldn't be copied to " + folder + ".");
        }
        try {
            return new Installed(manifest, target, checked(manifest, loader.load(target)));
        } catch (PluginException | RuntimeException | LinkageError e) {
            remove(target);
            if (e instanceof PluginException plugin) throw plugin;
            throw new PluginException("The plugin can't be loaded: " + e);
        }
    }

    void remove(Path jar) {
        try {
            Files.deleteIfExists(jar);
        } catch (IOException e) {
            markPending(jar);
        }
    }

    private static DynaPlugin checked(PluginManifest manifest, DynaPlugin plugin) throws PluginException {
        if (!manifest.id().equals(plugin.id())) {
            throw new PluginException("The plugin's id (" + plugin.id() + ") doesn't match its manifest ("
                    + manifest.id() + ").");
        }
        return plugin;
    }

    private List<Path> jars() {
        List<Path> jars = new ArrayList<>();
        if (!Files.isDirectory(folder)) return jars;
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(folder, "*.jar")) {
            for (Path jar : stream) jars.add(jar);
        } catch (IOException e) {
            System.err.println("Could not list plugins: " + e.getMessage());
        }
        jars.sort(Comparator.comparing(path -> path.getFileName().toString()));
        return jars;
    }

    private void markPending(Path jar) {
        try {
            Files.createDirectories(folder);
            Files.writeString(folder.resolve(PENDING), jar.getFileName() + System.lineSeparator(),
                    StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException e) {
            System.err.println("Could not schedule plugin removal: " + e.getMessage());
        }
    }

    private void retryPendingDeletes() {
        Path pending = folder.resolve(PENDING);
        if (!Files.exists(pending)) return;
        List<String> left = new ArrayList<>();
        try {
            for (String name : Files.readAllLines(pending, StandardCharsets.UTF_8)) {
                if (name.isBlank()) continue;
                Path target = folder.resolve(name.trim()).normalize();
                if (!folder.equals(target.getParent())) continue;
                try {
                    Files.deleteIfExists(target);
                } catch (IOException e) {
                    left.add(name.trim());
                }
            }
            if (left.isEmpty()) Files.delete(pending);
            else Files.write(pending, left, StandardCharsets.UTF_8);
        } catch (IOException e) {
            System.err.println("Could not finish removing plugins: " + e.getMessage());
        }
    }
}
