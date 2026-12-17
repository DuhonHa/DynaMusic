package com.duhonha.dynamusic.plugin;

import com.duhonha.dynamusic.plugin.api.PluginApi;
import com.google.gson.Gson;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

public record PluginManifest(String id, String name, String version, String author, int api, String description) {

    private static final Pattern ID = Pattern.compile("[a-z0-9][a-z0-9-]{1,40}");

    private static final class Raw {
        String id;
        String name;
        String version;
        String author;
        Integer api;
        String description;
    }

    public PluginInfo info() {
        return new PluginInfo(id, name, description, version, author);
    }

    static PluginManifest read(Path jar) throws PluginException {
        try (ZipFile zip = new ZipFile(jar.toFile())) {
            ZipEntry entry = zip.getEntry(PluginApi.MANIFEST);
            if (entry == null) throw new PluginException("This file is not a DynaMusic plugin: it has no "
                    + PluginApi.MANIFEST + ".");
            try (Reader reader = new InputStreamReader(zip.getInputStream(entry), StandardCharsets.UTF_8)) {
                return parse(reader);
            }
        } catch (IOException e) {
            throw new PluginException("This file can't be read as a plugin.");
        }
    }

    static PluginManifest parse(Reader reader) throws PluginException {
        Raw raw;
        try {
            raw = new Gson().fromJson(reader, Raw.class);
        } catch (JsonParseException e) {
            throw new PluginException("The plugin's " + PluginApi.MANIFEST + " is not valid JSON.");
        }
        if (raw == null) throw new PluginException("The plugin's " + PluginApi.MANIFEST + " is empty.");
        if (raw.id == null || !ID.matcher(raw.id).matches()) {
            throw new PluginException("The plugin id must use lowercase letters, digits and dashes.");
        }
        if (raw.name == null || raw.name.isBlank()) throw new PluginException("The plugin has no name.");
        if (raw.api == null || raw.api < 1) throw new PluginException("The plugin doesn't say which API it uses.");
        if (raw.api > PluginApi.VERSION) {
            throw new PluginException(raw.name + " needs a newer DynaMusic (plugin API " + raw.api + ").");
        }
        return new PluginManifest(raw.id, raw.name.trim(), orEmpty(raw.version), orEmpty(raw.author), raw.api,
                orEmpty(raw.description));
    }

    private static String orEmpty(String value) {
        return value == null ? "" : value.trim();
    }
}
