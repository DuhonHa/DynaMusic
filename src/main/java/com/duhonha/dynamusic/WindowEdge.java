package com.duhonha.dynamusic;

import javafx.scene.Cursor;

final class WindowEdge {

    static final int NONE = 0;
    static final int NORTH = 1;
    static final int SOUTH = 2;
    static final int WEST = 4;
    static final int EAST = 8;

    private WindowEdge() {
    }

    static int at(double x, double y, double width, double height, double border) {
        int edge = NONE;
        if (y < border) edge |= NORTH;
        if (y > height - border) edge |= SOUTH;
        if (x < border) edge |= WEST;
        if (x > width - border) edge |= EAST;
        return edge;
    }

    static Cursor cursor(int edge) {
        return switch (edge) {
            case NORTH -> Cursor.N_RESIZE;
            case SOUTH -> Cursor.S_RESIZE;
            case WEST -> Cursor.W_RESIZE;
            case EAST -> Cursor.E_RESIZE;
            case NORTH | WEST -> Cursor.NW_RESIZE;
            case NORTH | EAST -> Cursor.NE_RESIZE;
            case SOUTH | WEST -> Cursor.SW_RESIZE;
            case SOUTH | EAST -> Cursor.SE_RESIZE;
            default -> Cursor.DEFAULT;
        };
    }
}
