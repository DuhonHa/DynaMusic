package com.duhonha.dynamusic.service;

import com.duhonha.dynamusic.model.PlaylistItem;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.io.IOException;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class M3uPlaylistTest {

    @TempDir Path dir;

    @Test
    void readsTitlesAndLocationsSkippingOtherTags() {
        List<M3uPlaylist.Entry> entries = M3uPlaylist.parse("""
                \uFEFF#EXTM3U
                #EXTINF:123,Transcendent Beauty (胜景赛娑婆)
                E:\\Musica\\Wukong\\03 Transcendent Beauty.flac

                #EXTVLCOPT:network-caching=1000
                Album/02 Bare.flac
                """);

        assertEquals(2, entries.size());
        assertEquals("Transcendent Beauty (胜景赛娑婆)", entries.get(0).title());
        assertEquals("E:\\Musica\\Wukong\\03 Transcendent Beauty.flac", entries.get(0).location());
        assertNull(entries.get(1).title());
        assertEquals("Album/02 Bare.flac", entries.get(1).location());
    }

    @Test
    void titleDoesNotLeakIntoTheNextEntry() {
        List<M3uPlaylist.Entry> entries = M3uPlaylist.parse("#EXTINF:-1,One\r\na.flac\r\nb.flac\r\n");

        assertEquals("One", entries.get(0).title());
        assertNull(entries.get(1).title());
    }

    @Test
    void youtubeSourceSurvivesARoundTrip() {
        PlaylistItem video = new PlaylistItem(dir.resolve("v.m4a").toString(), "https://youtu.be/x", "Boss theme");
        PlaylistItem local = new PlaylistItem(dir.resolve("Song Name.flac").toString());

        List<M3uPlaylist.Entry> entries = M3uPlaylist.parse(M3uPlaylist.format(List.of(video, local)));

        assertEquals("https://youtu.be/x", entries.get(0).youtubeUrl());
        assertEquals("Boss theme", entries.get(0).title());
        assertEquals("Song Name", entries.get(1).title());
        assertNull(entries.get(1).youtubeUrl());
        assertEquals(dir.resolve("Song Name.flac").toAbsolutePath().toString(), entries.get(1).location());
    }

    @Test
    void writesUtf8WithHeaderAndCrlf() throws IOException {
        Path target = dir.resolve("out.m3u8");

        M3uPlaylist.write(target, List.of(new PlaylistItem(dir.resolve("Música.flac").toString())));

        String text = Files.readString(target, StandardCharsets.UTF_8);
        assertTrue(text.startsWith("#EXTM3U\r\n"));
        assertTrue(text.contains("Música.flac\r\n"));
    }

    @Test
    void legacyM3uInWindowsEncodingIsDecoded() throws IOException {
        Path legacy = dir.resolve("old.m3u");
        Files.write(legacy, "Canción.mp3\r\n".getBytes(Charset.forName("windows-1252")));

        assertEquals("Canción.mp3", M3uPlaylist.read(legacy).get(0).location());
    }

    @Test
    void recognisesPlaylistFilesByExtension() throws IOException {
        File upper = Files.writeString(dir.resolve("A.M3U8"), "").toFile();
        File audio = Files.writeString(dir.resolve("a.flac"), "").toFile();

        assertTrue(M3uPlaylist.isPlaylistFile(upper));
        assertFalse(M3uPlaylist.isPlaylistFile(audio));
        assertFalse(M3uPlaylist.isPlaylistFile(dir.resolve("missing.m3u8").toFile()));
        assertEquals("A", M3uPlaylist.nameOf(upper));
    }
}
