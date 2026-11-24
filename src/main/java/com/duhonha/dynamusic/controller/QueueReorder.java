package com.duhonha.dynamusic.controller;

final class QueueReorder {

    private QueueReorder() {
    }

    static int targetIndex(int from, int slot) {
        return slot > from ? slot - 1 : slot;
    }
}
