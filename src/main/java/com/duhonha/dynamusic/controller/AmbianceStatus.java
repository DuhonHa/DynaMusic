package com.duhonha.dynamusic.controller;

final class AmbianceStatus {

    static final String HIDDEN = "Hidden";

    private AmbianceStatus() {
    }

    static String subtitle(boolean showing, int screenNumber, boolean fullscreen) {
        if (!showing) return HIDDEN;
        String place = screenNumber > 0 ? "Screen " + screenNumber : "Screen";
        return place + " · " + (fullscreen ? "Fullscreen" : "Window");
    }
}
