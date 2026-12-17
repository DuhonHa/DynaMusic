package com.duhonha.dynamusic.controller;

enum LayoutWidth {
    WIDE(""),
    MEDIUM("layout-medium"),
    NARROW("layout-narrow");

    static final double MEDIUM_BELOW = 1100;
    static final double NARROW_BELOW = 800;

    private final String styleClass;

    LayoutWidth(String styleClass) {
        this.styleClass = styleClass;
    }

    static LayoutWidth of(double width) {
        if (width < NARROW_BELOW) return NARROW;
        if (width < MEDIUM_BELOW) return MEDIUM;
        return WIDE;
    }

    String styleClass() {
        return styleClass;
    }
}
