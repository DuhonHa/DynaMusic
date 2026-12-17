package com.duhonha.dynamusic.phoneremote;

import com.duhonha.dynamusic.plugin.api.Mood;

import java.util.Locale;
import java.util.Optional;

record Command(Action action, Mood mood, double volume) {

    enum Action { TOGGLE, NEXT, PREVIOUS, VOLUME, MOOD }

    static Optional<Command> parse(String action, String value) {
        if (action == null) return Optional.empty();
        return switch (action.toLowerCase(Locale.ROOT)) {
            case "toggle" -> Optional.of(new Command(Action.TOGGLE, null, 0));
            case "next" -> Optional.of(new Command(Action.NEXT, null, 0));
            case "previous" -> Optional.of(new Command(Action.PREVIOUS, null, 0));
            case "volume" -> volume(value);
            case "mood" -> mood(value);
            default -> Optional.empty();
        };
    }

    private static Optional<Command> volume(String value) {
        try {
            double level = Double.parseDouble(value);
            if (!Double.isFinite(level)) return Optional.empty();
            return Optional.of(new Command(Action.VOLUME, null, Math.max(0, Math.min(1, level))));
        } catch (NumberFormatException | NullPointerException e) {
            return Optional.empty();
        }
    }

    private static Optional<Command> mood(String value) {
        if (value == null) return Optional.empty();
        try {
            return Optional.of(new Command(Action.MOOD, Mood.valueOf(value.toUpperCase(Locale.ROOT)), 0));
        } catch (IllegalArgumentException e) {
            return Optional.empty();
        }
    }
}
