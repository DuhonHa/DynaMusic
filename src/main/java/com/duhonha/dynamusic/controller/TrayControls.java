package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import javafx.animation.PauseTransition;
import javafx.application.Platform;
import javafx.beans.value.ObservableBooleanValue;
import javafx.geometry.Rectangle2D;
import javafx.stage.Screen;
import javafx.stage.Stage;
import javafx.util.Duration;

import javax.imageio.ImageIO;
import java.awt.AWTException;
import java.awt.EventQueue;
import java.awt.Image;
import java.awt.MenuItem;
import java.awt.PopupMenu;
import java.awt.SystemTray;
import java.awt.TrayIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.IOException;
import java.util.Objects;

final class TrayControls {

    private static final String ICON_RESOURCE = "/icon.png";
    private static final String APP_NAME = "DynaMusic";
    private static final int TOOLTIP_LIMIT = 120;
    private static final double SETTLE_MILLIS = 400;

    private final MiniPlayer.Host host;
    private final Stage stage;
    private final Runnable exit;
    private final ObservableBooleanValue enabled;
    private final MenuItem playPause = new MenuItem("Play");
    private final MenuItem previous = new MenuItem("Previous");
    private final MenuItem next = new MenuItem("Next");
    private volatile TrayIcon icon;
    private final PauseTransition settle = new PauseTransition(Duration.millis(SETTLE_MILLIS));
    private Rectangle2D normalBounds;
    private Rectangle2D candidateBounds;
    private boolean maximizedBeforeTray = false;
    private boolean inTray = false;

    private TrayControls(MiniPlayer.Host host, Stage stage, Runnable exit, ObservableBooleanValue enabled) {
        this.host = host;
        this.stage = stage;
        this.exit = exit;
        this.enabled = enabled;
    }

    static Runnable install(MiniPlayer.Host host, Stage stage, Runnable exit, ObservableBooleanValue enabled) {
        TrayControls tray = new TrayControls(host, stage, exit, enabled);
        Platform.setImplicitExit(false);
        tray.watchWindow();
        host.nowPlaying().snapshotProperty().addListener((obs, oldValue, newValue) -> tray.show(newValue));
        enabled.addListener((obs, was, is) -> tray.showIcon(is));
        tray.showIcon(enabled.get());
        return tray::removeIcon;
    }

    private void watchWindow() {
        stage.xProperty().addListener((obs, oldValue, newValue) -> rememberBounds());
        stage.yProperty().addListener((obs, oldValue, newValue) -> rememberBounds());
        stage.widthProperty().addListener((obs, oldValue, newValue) -> rememberBounds());
        stage.heightProperty().addListener((obs, oldValue, newValue) -> rememberBounds());
        settle.setOnFinished(e -> commitBounds());
        rememberBounds();
        commitBounds();
        stage.iconifiedProperty().addListener((obs, was, is) -> {
            if (is) settle.stop();
            if (!is || !enabled.get() || icon == null) return;
            inTray = true;
            Platform.runLater(stage::hide);
        });
        stage.maximizedProperty().addListener((obs, was, is) -> settle.playFromStart());
        stage.showingProperty().addListener((obs, was, is) -> {
            if (is && inTray) Platform.runLater(this::comeBackFromTray);
        });
    }

    private void rememberBounds() {
        if (inTray || stage.isIconified() || stage.isMaximized() || !stage.isShowing()) return;
        Rectangle2D bounds = new Rectangle2D(stage.getX(), stage.getY(), stage.getWidth(), stage.getHeight());
        if (Screen.getScreensForRectangle(bounds).isEmpty()) return;
        candidateBounds = bounds;
        settle.playFromStart();
    }

    private void commitBounds() {
        if (inTray || stage.isIconified()) return;
        maximizedBeforeTray = stage.isMaximized();
        if (!maximizedBeforeTray && candidateBounds != null) normalBounds = candidateBounds;
    }

    private void comeBackFromTray() {
        inTray = false;
        stage.setIconified(false);
        if (normalBounds != null) {
            stage.setX(normalBounds.getMinX());
            stage.setY(normalBounds.getMinY());
            stage.setWidth(normalBounds.getWidth());
            stage.setHeight(normalBounds.getHeight());
        }
        stage.setMaximized(maximizedBeforeTray);
        stage.toFront();
        stage.requestFocus();
    }

    private void showIcon(boolean on) {
        if (!on && icon == null) return;
        EventQueue.invokeLater(() -> {
            if (!SystemTray.isSupported()) return;
            if (on && icon == null) addIcon();
            if (!on && icon != null) removeIcon();
        });
    }

    private void addIcon() {
        try {
            Image image = ImageIO.read(Objects.requireNonNull(TrayControls.class.getResource(ICON_RESOURCE)));
            TrayIcon created = new TrayIcon(image, APP_NAME, menu());
            created.setImageAutoSize(true);
            created.addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent e) {
                    if (e.getButton() == MouseEvent.BUTTON1) Platform.runLater(TrayControls.this::restore);
                }
            });
            SystemTray.getSystemTray().add(created);
            icon = created;
            Platform.runLater(() -> show(host.nowPlaying().get()));
        } catch (IOException | AWTException e) {
            System.err.println("Tray icon unavailable: " + e.getMessage());
        }
    }

    private void removeIcon() {
        TrayIcon shown = icon;
        if (shown != null) SystemTray.getSystemTray().remove(shown);
        icon = null;
    }

    private PopupMenu menu() {
        MenuItem open = new MenuItem("Open DynaMusic");
        MenuItem quit = new MenuItem("Exit");
        open.addActionListener(e -> Platform.runLater(this::restore));
        playPause.addActionListener(e -> Platform.runLater(host::togglePlayback));
        previous.addActionListener(e -> Platform.runLater(host::playPrevious));
        next.addActionListener(e -> Platform.runLater(host::playNext));
        quit.addActionListener(e -> {
            removeIcon();
            Platform.runLater(exit);
        });
        PopupMenu menu = new PopupMenu();
        menu.add(open);
        menu.addSeparator();
        menu.add(playPause);
        menu.add(previous);
        menu.add(next);
        menu.addSeparator();
        menu.add(quit);
        return menu;
    }

    private void show(NowPlaying current) {
        TransportAvailability supported = TransportAvailability.of(current.source());
        String label = current.playing() ? "Pause" : "Play";
        String tooltip = current.title().isEmpty() ? APP_NAME : APP_NAME + " - " + current.title();
        String shortTooltip = tooltip.length() > TOOLTIP_LIMIT ? tooltip.substring(0, TOOLTIP_LIMIT) : tooltip;
        EventQueue.invokeLater(() -> {
            playPause.setLabel(label);
            playPause.setEnabled(!current.isBusy());
            previous.setEnabled(supported.previous());
            next.setEnabled(supported.next());
            if (icon != null) icon.setToolTip(shortTooltip);
        });
    }

    private void restore() {
        stage.show();
        stage.setIconified(false);
        stage.toFront();
    }
}
