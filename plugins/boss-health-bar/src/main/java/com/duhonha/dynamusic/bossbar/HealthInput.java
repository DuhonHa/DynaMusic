package com.duhonha.dynamusic.bossbar;

import java.util.OptionalInt;

final class HealthInput {

    private HealthInput() {}

    static OptionalInt resolve(String text, int current) {
        String value = text == null ? "" : text.replace(" ", "");
        if (value.isEmpty()) return OptionalInt.empty();
        try {
            int number = Integer.parseInt(value);
            boolean relative = value.charAt(0) == '-' || value.charAt(0) == '+';
            return OptionalInt.of(relative ? Math.addExact(current, number) : number);
        } catch (NumberFormatException | ArithmeticException e) {
            return OptionalInt.empty();
        }
    }
}
