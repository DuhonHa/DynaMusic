package com.duhonha.dynamusic.bossbar;

import com.duhonha.dynamusic.plugin.api.DynaPlugin;
import com.duhonha.dynamusic.plugin.api.Mood;
import com.duhonha.dynamusic.plugin.api.PluginContext;
import com.google.gson.JsonObject;

public final class BossHealthBarPlugin implements DynaPlugin {

    private static final String ID = "boss-health-bar";
    private static final String KEY_NAME = "name";
    private static final String KEY_MAX = "max";
    private static final String KEY_CURRENT = "current";
    private static final String KEY_ON_LOW = "onLow";
    private static final String DEFAULT_NAME = "Boss";
    private static final String STYLESHEET =
            BossHealthBarPlugin.class.getResource("/boss-health-bar.css").toExternalForm();

    private PluginContext context;
    private BossHealth health;
    private String bossName;
    private LowHealthAction onLow;
    private BossBarView view;
    private BossControls controls;

    @Override
    public String id() {
        return ID;
    }

    @Override
    public String name() {
        return "Boss health bar";
    }

    @Override
    public String description() {
        return "Shows the boss name and health bar on the scene, without numbers. "
                + "Set HP from here: type -25 for damage, +10 to heal or 50 to set it. "
                + "You also choose what happens at 30%: nothing, switch to Raged, "
                + "or switch to Raged and start the music.";
    }

    @Override
    public void start(PluginContext ctx) {
        this.context = ctx;
        JsonObject settings = ctx.settings();
        bossName = readString(settings, KEY_NAME, DEFAULT_NAME);
        int max = readInt(settings, KEY_MAX, BossHealth.DEFAULT_MAX);
        int current = readInt(settings, KEY_CURRENT, max);
        onLow = LowHealthAction.parse(readString(settings, KEY_ON_LOW, LowHealthAction.DEFAULT.name()));
        health = new BossHealth(max, current);
        ctx.overlay().getStylesheets().add(STYLESHEET);
        ctx.controls().getStylesheets().add(STYLESHEET);
        view = new BossBarView(ctx.overlay());
        controls = new BossControls(ctx.controls(), new Actions());
        refresh(false);
    }

    @Override
    public void stop() {
        if (view != null) view.stop();
        if (context != null) {
            context.overlay().getChildren().clear();
            context.controls().getChildren().clear();
            context.overlay().getStylesheets().remove(STYLESHEET);
            context.controls().getStylesheets().remove(STYLESHEET);
        }
        context = null;
        view = null;
        controls = null;
    }

    private static String readString(JsonObject settings, String key, String fallback) {
        try {
            String value = settings.get(key).getAsString();
            return value.isBlank() ? fallback : value;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private static int readInt(JsonObject settings, String key, int fallback) {
        try {
            return settings.get(key).getAsInt();
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    private void apply(boolean crossedIntoLow) {
        persist();
        refresh(true);
        if (!crossedIntoLow || !onLow.switchesMood() || context == null) return;
        if (!context.requestMood(Mood.RAGED, onLow.startsPlaying())) health.rearm();
    }

    private void persist() {
        if (context == null) return;
        JsonObject settings = context.settings();
        settings.addProperty(KEY_NAME, bossName);
        settings.addProperty(KEY_MAX, health.max());
        settings.addProperty(KEY_CURRENT, health.current());
        settings.addProperty(KEY_ON_LOW, onLow.name());
        context.saveSettings();
    }

    private void refresh(boolean animate) {
        if (view == null || controls == null) return;
        view.show(bossName, health, animate);
        controls.show(bossName, health, onLow);
    }

    private final class Actions implements BossControls.Actions {

        @Override
        public void rename(String name) {
            String trimmed = name.trim();
            if (trimmed.isEmpty() || trimmed.equals(bossName)) {
                refresh(false);
                return;
            }
            bossName = trimmed;
            persist();
            refresh(false);
        }

        @Override
        public void changeMax(int max) {
            if (max < 1 || max == health.max()) {
                refresh(false);
                return;
            }
            apply(health.setMax(max));
        }

        @Override
        public void setHealth(int value) {
            apply(health.set(value));
        }

        @Override
        public void cycleOnLow() {
            onLow = onLow.next();
            persist();
            refresh(false);
        }
    }
}
