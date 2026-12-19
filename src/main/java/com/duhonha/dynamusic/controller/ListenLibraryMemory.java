package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.config.SessionConfig;

final class ListenLibraryMemory {

    private final SessionConfig session;
    private final Runnable save;

    ListenLibraryMemory(SessionConfig session, Runnable save) {
        this.session = session;
        this.save = save;
    }

    void remember(boolean collapsed) {
        session.setLibraryCollapsed(collapsed);
        save.run();
    }
}
