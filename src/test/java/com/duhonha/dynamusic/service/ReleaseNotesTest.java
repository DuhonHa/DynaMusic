package com.duhonha.dynamusic.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.duhonha.dynamusic.config.SessionConfig;
import com.duhonha.dynamusic.service.ReleaseNotes.Release;
import com.duhonha.dynamusic.service.UpdateChecker.Version;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReleaseNotesTest {

    private static final String NOTES = """
            ## 2.3.0
            - Third

            ## 2.2.0
            - Second a
            - Second b

            ## 2.1.0
            - First
            """;

    private static final List<Release> ALL = ReleaseNotes.parse(NOTES);

    private static Optional<Version> v(String text) {
        return Version.parse(text);
    }

    private static List<String> versions(List<Release> releases) {
        return releases.stream().map(r -> r.version().toString()).toList();
    }

    @Test
    void parsesEachVersionWithItsChanges() {
        assertEquals(List.of("2.3.0", "2.2.0", "2.1.0"), versions(ALL));
        assertEquals(List.of("Second a", "Second b"), ALL.get(1).changes());
    }

    @Test
    void showsEverythingSinceTheLastSeenVersionNewestFirst() {
        assertEquals(List.of("2.3.0", "2.2.0"), versions(ReleaseNotes.toShow(ALL, v("2.3.0"), "2.1.0")));
    }

    @Test
    void neverShowsNotesNewerThanTheRunningVersion() {
        assertEquals(List.of("2.2.0"), versions(ReleaseNotes.toShow(ALL, v("2.2.0"), "2.1.0")));
    }

    @Test
    void showsNothingOnceSeen() {
        assertTrue(ReleaseNotes.toShow(ALL, v("2.2.0"), "2.2.0").isEmpty());
    }

    @Test
    void aFreshInstallShowsNothing() {
        assertTrue(ReleaseNotes.toShow(ALL, v("2.2.0"), SessionConfig.FRESH_INSTALL).isEmpty());
    }

    @Test
    void comingFromAVersionThatDidNotRecordShowsOnlyTheRunningVersion() {
        assertEquals(List.of("2.2.0"), versions(ReleaseNotes.toShow(ALL, v("2.2.0"), null)));
    }

    @Test
    void aBuildWithoutVersionShowsNothing() {
        assertTrue(ReleaseNotes.toShow(ALL, Optional.empty(), null).isEmpty());
    }

    @Test
    void forVersionReturnsOnlyTheRunningRelease() {
        assertEquals(List.of("2.2.0"), versions(ReleaseNotes.forVersion(ALL, v("2.2.0"))));
        assertTrue(ReleaseNotes.forVersion(ALL, v("9.9.9")).isEmpty());
        assertTrue(ReleaseNotes.forVersion(ALL, Optional.empty()).isEmpty());
    }

    @Test
    void theBundledNotesParse() {
        List<Release> bundled = ReleaseNotes.bundled();
        assertFalse(bundled.isEmpty());
        assertTrue(bundled.stream().noneMatch(r -> r.changes().isEmpty()));
    }

    @Test
    void aFreshSessionRecordsAFreshInstall() {
        assertEquals(SessionConfig.FRESH_INSTALL, SessionConfig.firstRun().getLastSeenVersion());
    }
}
