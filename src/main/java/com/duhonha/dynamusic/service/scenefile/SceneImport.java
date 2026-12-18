package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.model.Scene;
import com.duhonha.dynamusic.service.TrackRelinker;
import com.google.gson.JsonElement;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class SceneImport {

    public record Imported(Scene scene, MediaTally tracks, MediaTally backgrounds, List<String> warnings) {
    }

    public record Result(File source, List<Imported> scenes, String error) {

        public boolean failed() {
            return error != null;
        }
    }

    public static final String UNREADABLE = "could not be read";
    public static final String INVALID_JSON = "is not valid JSON";

    private SceneImport() {
    }

    public static List<Result> readAll(List<File> files, Optional<Path> libraryRoot) {
        TrackRelinker relinker = new TrackRelinker(searchRoots(files, libraryRoot), SceneMediaFiles::collect);
        List<Result> results = new ArrayList<>();
        for (File file : files) results.add(read(file, relinker));
        return results;
    }

    static List<Path> searchRoots(List<File> files, Optional<Path> libraryRoot) {
        List<Path> roots = new ArrayList<>();
        libraryRoot.ifPresent(roots::add);
        for (File file : files) {
            Path folder = file.getAbsoluteFile().toPath().getParent();
            if (folder != null && folder.getParent() != null) roots.add(folder);
        }
        return roots;
    }

    static Result read(File file, TrackRelinker relinker) {
        String text;
        try {
            text = Files.readString(file.toPath(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return failed(file, UNREADABLE);
        }
        JsonElement root;
        try {
            root = JsonParser.parseString(text.startsWith("﻿") ? text.substring(1) : text);
        } catch (JsonParseException e) {
            return failed(file, INVALID_JSON);
        }
        SceneDocument document = SceneDocument.of(root);
        if (document.error() != null) return failed(file, document.error());
        ScenePaths paths = new ScenePaths(relinker, file.getAbsoluteFile().toPath().getParent());
        List<Imported> scenes = new ArrayList<>();
        for (var json : document.scenes()) scenes.add(new SceneReader(paths).read(json, SceneFormat.nameOf(file)));
        return new Result(file, scenes, null);
    }

    private static Result failed(File file, String error) {
        return new Result(file, List.of(), error);
    }
}
