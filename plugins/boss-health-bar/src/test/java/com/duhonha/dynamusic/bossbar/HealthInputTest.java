package com.duhonha.dynamusic.bossbar;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class HealthInputTest {

    @Test
    void minusDealsDamage() {
        assertEquals(OptionalInt.of(75), HealthInput.resolve("-25", 100));
        assertEquals(OptionalInt.of(75), HealthInput.resolve(" - 25 ", 100));
    }

    @Test
    void plusHeals() {
        assertEquals(OptionalInt.of(60), HealthInput.resolve("+10", 50));
    }

    @Test
    void bareNumberSetsHp() {
        assertEquals(OptionalInt.of(42), HealthInput.resolve("42", 100));
        assertEquals(OptionalInt.of(0), HealthInput.resolve("0", 100));
    }

    @Test
    void junkIsIgnored() {
        assertEquals(OptionalInt.empty(), HealthInput.resolve("", 100));
        assertEquals(OptionalInt.empty(), HealthInput.resolve(null, 100));
        assertEquals(OptionalInt.empty(), HealthInput.resolve("abc", 100));
        assertEquals(OptionalInt.empty(), HealthInput.resolve("-", 100));
        assertEquals(OptionalInt.empty(), HealthInput.resolve("+2147483647", 10));
    }
}
