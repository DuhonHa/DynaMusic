package com.duhonha.dynamusic;

import javafx.geometry.Rectangle2D;
import javafx.scene.paint.Color;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.stage.StageStyle;

final class MainWindow {

    static final double MIN_WIDTH = 640;
    static final double MIN_HEIGHT = 520;
    static final Color BACKGROUND = Color.web("#1e1e24");
    private static final String ENABLE_PREVIEW = "javafx.enablePreview";
    private static final String SUPPRESS_PREVIEW_WARNING = "javafx.suppressPreviewWarning";
    private static final double SCREEN_WIDTH_SHARE = 0.72;
    private static final double SCREEN_HEIGHT_SHARE = 0.82;

    private MainWindow() {
    }

    static void enablePreviewFeatures() {
        if (System.getProperty(ENABLE_PREVIEW) == null) System.setProperty(ENABLE_PREVIEW, "true");
        if (System.getProperty(SUPPRESS_PREVIEW_WARNING) == null) System.setProperty(SUPPRESS_PREVIEW_WARNING, "true");
    }

    static void useNativeFrame(Stage stage) {
        stage.initStyle(StageStyle.EXTENDED);
    }

    static void sizeForScreen(Stage stage) {
        stage.setMinWidth(MIN_WIDTH);
        stage.setMinHeight(MIN_HEIGHT);
        Rectangle2D area = Screen.getPrimary().getVisualBounds();
        stage.setWidth(Math.max(MIN_WIDTH, area.getWidth() * SCREEN_WIDTH_SHARE));
        stage.setHeight(Math.max(MIN_HEIGHT, area.getHeight() * SCREEN_HEIGHT_SHARE));
        stage.centerOnScreen();
    }
}
