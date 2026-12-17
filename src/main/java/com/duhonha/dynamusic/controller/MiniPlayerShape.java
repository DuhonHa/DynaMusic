package com.duhonha.dynamusic.controller;

enum MiniPlayerShape {
    SQUARE(320, 460),
    PILL(560, 96);

    static final double PILL_BELOW = 240;
    static final double MIN_WIDTH = 300;
    static final double MIN_HEIGHT = 88;

    private final double width;
    private final double height;

    MiniPlayerShape(double width, double height) {
        this.width = width;
        this.height = height;
    }

    static MiniPlayerShape of(double height) {
        return height < PILL_BELOW ? PILL : SQUARE;
    }

    MiniPlayerShape other() {
        return this == SQUARE ? PILL : SQUARE;
    }

    double width() {
        return width;
    }

    double height() {
        return height;
    }
}
