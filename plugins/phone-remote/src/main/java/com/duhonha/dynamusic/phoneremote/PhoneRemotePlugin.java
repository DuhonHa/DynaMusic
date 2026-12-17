package com.duhonha.dynamusic.phoneremote;

import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.plugin.api.NowPlayingInfo;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import com.google.gson.JsonObject;
import javafx.application.Platform;

import java.io.IOException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.function.Supplier;

public final class PhoneRemotePlugin implements DynaPlugin {

    private static final int DEFAULT_PORT = 8765;
    private static final String KEY_ACCESS = "key";
    private static final long FX_TIMEOUT_MS = 2000;

    private volatile PluginContext context;
    private volatile AccessKey key;
    private RemoteServer server;
    private RemotePanel panel;

    @Override
    public String id() {
        return "phone-remote";
    }

    @Override
    public String name() {
        return "Phone remote";
    }

    @Override
    public String description() {
        return "Control DynaMusic from a phone on the same Wi-Fi.";
    }

    @Override
    public void start(PluginContext ctx) {
        this.context = ctx;
        this.key = savedKey(ctx);
        panel = new RemotePanel(ctx.controls(), this::newLink);
        RemotePanel shown = panel;
        ctx.addMenuItem("Show phone remote code", () -> shown.showBig(ctx.mainWindow()));
        ctx.addMenuItem("Copy phone remote link", shown::copyLink);
        try {
            server = RemoteServer.start(port(ctx.settings()), () -> key, new Bridge());
            panel.showLink(link());
        } catch (IOException e) {
            panel.showError("Couldn't start the phone remote: " + e.getMessage());
        }
    }

    @Override
    public void stop() {
        if (panel != null) panel.close();
        if (server != null) server.stop();
        server = null;
        if (context != null) context.controls().getChildren().clear();
        context = null;
        panel = null;
    }

    private void newLink() {
        key = AccessKey.random();
        saveKey(context, key);
        if (server != null) panel.showLink(link());
    }

    private String link() {
        return "http://" + LanAddress.find() + ":" + server.port() + "/?k=" + key.value();
    }

    private static AccessKey savedKey(PluginContext ctx) {
        try {
            AccessKey saved = AccessKey.parse(ctx.settings().get(KEY_ACCESS).getAsString());
            if (saved != null) return saved;
        } catch (RuntimeException ignored) {
            return fresh(ctx);
        }
        return fresh(ctx);
    }

    private static AccessKey fresh(PluginContext ctx) {
        AccessKey created = AccessKey.random();
        saveKey(ctx, created);
        return created;
    }

    private static void saveKey(PluginContext ctx, AccessKey value) {
        if (ctx == null) return;
        ctx.settings().addProperty(KEY_ACCESS, value.value());
        ctx.saveSettings();
    }

    private static int port(JsonObject settings) {
        try {
            int port = settings.get("port").getAsInt();
            return port > 0 && port < 65536 ? port : DEFAULT_PORT;
        } catch (RuntimeException e) {
            return DEFAULT_PORT;
        }
    }

    private static <T> T onFx(Supplier<T> task, T fallback) {
        CompletableFuture<T> result = new CompletableFuture<>();
        Platform.runLater(() -> {
            try {
                result.complete(task.get());
            } catch (RuntimeException e) {
                result.complete(fallback);
            }
        });
        try {
            return result.get(FX_TIMEOUT_MS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return fallback;
        } catch (ExecutionException | TimeoutException e) {
            return fallback;
        }
    }

    private final class Bridge implements RemoteServer.Remote {

        @Override
        public String state() {
            return onFx(this::snapshot, "{}");
        }

        @Override
        public boolean run(Command command) {
            return onFx(() -> apply(command), false);
        }

        private String snapshot() {
            PluginContext ctx = context;
            if (ctx == null) return "{}";
            NowPlayingInfo playing = ctx.playback().nowPlaying();
            JsonObject json = new JsonObject();
            json.addProperty("title", playing.title());
            json.addProperty("detail", playing.detail());
            json.addProperty("source", playing.source());
            json.addProperty("playing", playing.playing());
            json.addProperty("volume", ctx.playback().volume());
            Mood mood = ctx.currentMood();
            json.addProperty("mood", mood == null ? "" : mood.name());
            return json.toString();
        }

        private boolean apply(Command command) {
            PluginContext ctx = context;
            if (ctx == null) return false;
            switch (command.action()) {
                case TOGGLE -> ctx.playback().togglePlay();
                case NEXT -> ctx.playback().next();
                case PREVIOUS -> ctx.playback().previous();
                case VOLUME -> ctx.playback().setVolume(command.volume());
                case MOOD -> {
                    return ctx.requestMood(command.mood());
                }
                default -> {
                    return false;
                }
            }
            return true;
        }
    }
}
