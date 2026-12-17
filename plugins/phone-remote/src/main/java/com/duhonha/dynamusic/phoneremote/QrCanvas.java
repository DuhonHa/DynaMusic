package com.duhonha.dynamusic.phoneremote;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;

final class QrCanvas extends Canvas {

    private static final int QUIET = 4;

    private final int scale;

    QrCanvas(int scale) {
        this.scale = scale;
    }

    void show(String text) {
        GraphicsContext g = getGraphicsContext2D();
        if (text == null || text.isEmpty()) {
            setWidth(0);
            setHeight(0);
            return;
        }
        QrCode qr = QrCode.encode(text);
        int side = (qr.size() + QUIET * 2) * scale;
        setWidth(side);
        setHeight(side);
        g.setFill(Color.WHITE);
        g.fillRect(0, 0, side, side);
        g.setFill(Color.BLACK);
        for (int y = 0; y < qr.size(); y++) {
            for (int x = 0; x < qr.size(); x++) {
                if (qr.dark(x, y)) g.fillRect((x + QUIET) * scale, (y + QUIET) * scale, scale, scale);
            }
        }
    }
}
