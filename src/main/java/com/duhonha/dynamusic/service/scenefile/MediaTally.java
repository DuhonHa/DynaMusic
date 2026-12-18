package com.duhonha.dynamusic.service.scenefile;

import java.util.ArrayList;
import java.util.List;

public final class MediaTally {

    private final List<String> missing = new ArrayList<>();
    private int total;

    void add(boolean found, String name) {
        total++;
        if (!found) missing.add(name);
    }

    public int total() {
        return total;
    }

    public int found() {
        return total - missing.size();
    }

    public List<String> missing() {
        return List.copyOf(missing);
    }
}
