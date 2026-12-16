package com.duhonha.dynamusic;

import javafx.scene.Cursor;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class WindowEdgeTest {

    private static final double BORDER = 7;

    @Test
    void theInsideOfTheWindowIsNoEdge() {
        assertEquals(WindowEdge.NONE, WindowEdge.at(20, 300, 1200, 800, BORDER));
        assertEquals(Cursor.DEFAULT, WindowEdge.cursor(WindowEdge.NONE));
    }

    @Test
    void theLeftBorderResizesHorizontally() {
        int edge = WindowEdge.at(3, 300, 1200, 800, BORDER);
        assertEquals(WindowEdge.WEST, edge);
        assertEquals(Cursor.W_RESIZE, WindowEdge.cursor(edge));
    }

    @Test
    void cornersCombineTwoEdges() {
        int edge = WindowEdge.at(1198, 798, 1200, 800, BORDER);
        assertEquals(WindowEdge.SOUTH | WindowEdge.EAST, edge);
        assertEquals(Cursor.SE_RESIZE, WindowEdge.cursor(edge));
    }
}
