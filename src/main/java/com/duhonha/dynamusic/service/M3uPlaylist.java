package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.model.PlaylistItem;

import java.io.File;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.Charset;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class M3uPlaylist {

    public record Entry(String location, String title, String youtubeUrl) {
    }

    public static final String EXPORT_EXTENSION = "m3u8";

    private static final List<String> EXTENSIONS = List.of("m3u", EXPORT_EXTENSION);
    private static final String HEADER = "#EXTM3U";
    private static final String INFO_PREFIX = "#EXTINF:";
    private static final String YOUTUBE_PREFIX = "#DYNAMUSIC-YOUTUBE:";
    private static final String UNKNOWN_DURATION = "-1";
    private static final String LINE_BREAK = "\r\n";
    private static final char BOM = '﻿';
    private static final String LEGACY_CHARSET = "windows-1252";

    private M3uPlaylist() {
    }

    public static boolean isPlaylistFile(File file) {
        return hasPlaylistExtension(file) && file.isFile();
    }

    public static boolean hasPlaylistExtension(File file) {
        if (file == null) return false;
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot >= 0 && EXTENSIONS.contains(name.substring(dot + 1).toLowerCase(Locale.ROOT));
    }

    public static String nameOf(File file) {
        String name = file.getName();
        int dot = name.lastIndexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    public static List<Entry> read(Path file) throws IOException {
        return parse(decode(Files.readAllBytes(file)));
    }

    public static void write(Path file, List<PlaylistItem> items) throws IOException {
        Files.writeString(file, format(items), StandardCharsets.UTF_8);
    }

    static String decode(byte[] bytes) {
        try {
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(bytes))
                    .toString();
        } catch (CharacterCodingException e) {
            Charset legacy = Charset.isSupported(LEGACY_CHARSET)
                    ? Charset.forName(LEGACY_CHARSET) : StandardCharsets.ISO_8859_1;
            return new String(bytes, legacy);
        }
    }

    static List<Entry> parse(String text) {
        List<Entry> entries = new ArrayList<>();
        String title = null;
        String youtubeUrl = null;
        for (String raw : text.split("\\R")) {
            String line = stripBom(raw).strip();
            if (line.isEmpty()) continue;
            if (line.regionMatches(true, 0, INFO_PREFIX, 0, INFO_PREFIX.length())) {
                title = titleOf(line);
            } else if (line.regionMatches(true, 0, YOUTUBE_PREFIX, 0, YOUTUBE_PREFIX.length())) {
                youtubeUrl = blankToNull(line.substring(YOUTUBE_PREFIX.length()).strip());
            } else if (line.charAt(0) != '#') {
                entries.add(new Entry(line, title, youtubeUrl));
                title = null;
                youtubeUrl = null;
            }
        }
        return entries;
    }

    static String format(List<PlaylistItem> items) {
        StringBuilder out = new StringBuilder(HEADER).append(LINE_BREAK);
        for (PlaylistItem item : items) {
            if (item.getPath() == null || item.getPath().isBlank()) continue;
            out.append(INFO_PREFIX).append(UNKNOWN_DURATION).append(',')
                    .append(singleLine(titleFor(item))).append(LINE_BREAK);
            if (item.getYoutubeUrl() != null && !item.getYoutubeUrl().isBlank()) {
                out.append(YOUTUBE_PREFIX).append(singleLine(item.getYoutubeUrl())).append(LINE_BREAK);
            }
            out.append(new File(item.getPath()).getAbsolutePath()).append(LINE_BREAK);
        }
        return out.toString();
    }

    private static String titleFor(PlaylistItem item) {
        if (item.getTitle() != null && !item.getTitle().isBlank()) return item.getTitle();
        return nameOf(new File(item.getPath()));
    }

    private static String titleOf(String infoLine) {
        int comma = infoLine.indexOf(',');
        return comma < 0 ? null : blankToNull(infoLine.substring(comma + 1).strip());
    }

    private static String stripBom(String line) {
        return !line.isEmpty() && line.charAt(0) == BOM ? line.substring(1) : line;
    }

    private static String singleLine(String text) {
        return text.replaceAll("[\\r\\n]+", " ");
    }

    private static String blankToNull(String text) {
        return text == null || text.isEmpty() ? null : text;
    }
}
