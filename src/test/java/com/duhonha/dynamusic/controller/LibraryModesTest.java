package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.AppMode;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LibraryModesTest {

    private static final class FakePanel implements LibraryModes.Panel {
        private boolean visible = true;

        @Override
        public boolean isVisible() {
            return visible;
        }

        @Override
        public void set(boolean visible) {
            this.visible = visible;
        }
    }

    @Test
    void sessionStartsCollapsed() {
        FakePanel panel = new FakePanel();
        new LibraryModes(panel, AppMode.SESSION, collapsed -> { });
        assertFalse(panel.isVisible());
    }

    @Test
    void listenStartsShown() {
        FakePanel panel = new FakePanel();
        new LibraryModes(panel, AppMode.LISTEN, collapsed -> { });
        assertTrue(panel.isVisible());
    }

    @Test
    void eachModeRemembersItsOwnState() {
        FakePanel panel = new FakePanel();
        LibraryModes modes = new LibraryModes(panel, AppMode.SESSION, collapsed -> { });
        modes.toggle();
        assertTrue(panel.isVisible());
        modes.enter(AppMode.LISTEN);
        assertTrue(panel.isVisible());
        modes.toggle();
        assertFalse(panel.isVisible());
        modes.enter(AppMode.SESSION);
        assertTrue(panel.isVisible());
        modes.enter(AppMode.LISTEN);
        assertFalse(panel.isVisible());
    }

    @Test
    void showOpensACollapsedPanelOnceAndKeepsAnOpenOne() {
        FakePanel panel = new FakePanel();
        LibraryModes modes = new LibraryModes(panel, AppMode.SESSION, collapsed -> { });
        modes.show();
        assertTrue(panel.isVisible());
        modes.show();
        assertTrue(panel.isVisible());
    }

    @Test
    void onlyListenStateIsPersisted() {
        FakePanel panel = new FakePanel();
        List<Boolean> saved = new ArrayList<>();
        LibraryModes modes = new LibraryModes(panel, AppMode.SESSION, saved::add);
        modes.toggle();
        assertTrue(saved.isEmpty());
        modes.enter(AppMode.LISTEN);
        modes.toggle();
        assertEquals(List.of(true), saved);
    }

    @Test
    void restoredListenStateApplies() {
        FakePanel panel = new FakePanel();
        LibraryModes modes = new LibraryModes(panel, AppMode.LISTEN, collapsed -> { });
        modes.restoreListen(true);
        assertFalse(panel.isVisible());
    }
}
