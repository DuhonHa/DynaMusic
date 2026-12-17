package com.duhonha.dynamusic.controller;

import com.duhonha.dynamusic.model.NowPlaying;
import com.duhonha.dynamusic.plugin.PluginManager;
import com.duhonha.dynamusic.plugin.PluginServices;
import com.duhonha.dynamusic.plugin.api.NowPlayingInfo;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.MenuItem;
import javafx.stage.Window;

final class PluginBridge implements PluginServices {

    private final NowPlayingBarController.Host host;
    private final NowPlayingBarController bar;
    private final MainMenuController menu;
    private final Node anchor;

    private PluginBridge(NowPlayingBarController.Host host, NowPlayingBarController bar, MainMenuController menu,
                         Node anchor) {
        this.host = host;
        this.bar = bar;
        this.menu = menu;
        this.anchor = anchor;
    }

    static void attach(PluginManager plugins, NowPlayingBarController.Host host, NowPlayingBarController bar,
                       MainMenuController menu, Node anchor) {
        plugins.setServices(new PluginBridge(host, bar, menu, anchor));
        host.nowPlaying().snapshotProperty()
                .addListener((obs, oldValue, newValue) -> plugins.nowPlayingChanged(info(newValue)));
    }

    static NowPlayingInfo info(NowPlaying playing) {
        if (playing == null) return NowPlayingInfo.NONE;
        return new NowPlayingInfo(playing.title(), playing.detail(), playing.badge(), playing.playing());
    }

    @Override
    public NowPlayingInfo nowPlaying() {
        return info(host.nowPlaying().get());
    }

    @Override
    public void togglePlay() {
        host.togglePlayback();
    }

    @Override
    public void next() {
        host.playNext();
    }

    @Override
    public void previous() {
        host.playPrevious();
    }

    @Override
    public void seek(double fraction) {
        host.seekActive(fraction);
    }

    @Override
    public double volume() {
        return host.session().getMasterVolume();
    }

    @Override
    public void setVolume(double volume) {
        bar.restoreVolume(volume);
        host.saveSession();
    }

    @Override
    public Window mainWindow() {
        Scene scene = anchor.getScene();
        return scene == null ? null : scene.getWindow();
    }

    @Override
    public void addMenuItem(MenuItem item) {
        menu.addPluginItem(item);
    }

    @Override
    public void removeMenuItem(MenuItem item) {
        menu.removePluginItem(item);
    }
}
