package com.duhonha.dynamusic.service.scenefile;

import com.duhonha.dynamusic.service.AudioFileCollector;

import java.io.File;
import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;

final class SceneMediaFiles {

    private static final Set<String> BACKGROUNDS = Set.of("png", "jpg", "jpeg", "bmp", "gif", "mp4", "avi");

    private SceneMediaFiles() {
    }

    static boolean isMedia(File file) {
        return AudioFileCollector.isAudioFile(file) || isBackground(file);
    }

    static boolean isBackground(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && BACKGROUNDS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    static List<File> collect(File folder) {
        List<File> found = new ArrayList<>();
        if (folder == null || !folder.isDirectory()) return found;
        try {
            Files.walkFileTree(folder.toPath(), new SimpleFileVisitor<>() {
                @Override
                public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) {
                    if (attrs.isRegularFile() && isMedia(file.toFile())) found.add(file.toFile());
                    return FileVisitResult.CONTINUE;
                }

                @Override
                public FileVisitResult visitFileFailed(Path file, IOException error) {
                    return FileVisitResult.CONTINUE;
                }
            });
        } catch (IOException e) {
            System.err.println("Could not read folder: " + e.getMessage());
        }
        return found;
    }
}
