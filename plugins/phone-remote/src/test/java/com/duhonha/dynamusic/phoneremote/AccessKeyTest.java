package com.duhonha.dynamusic.phoneremote;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AccessKeyTest {

    @Test
    void randomKeysAreLongAndDifferent() {
        AccessKey a = AccessKey.random();
        assertEquals(24, a.value().length());
        assertNotEquals(a.value(), AccessKey.random().value());
    }

    @Test
    void matchesOnlyTheSameValue() {
        AccessKey key = AccessKey.of("abc123");
        assertTrue(key.matches("abc123"));
        assertFalse(key.matches("abc124"));
        assertFalse(key.matches(""));
        assertFalse(key.matches(null));
    }

    @Test
    void parseAcceptsOnlySavedKeys() {
        AccessKey key = AccessKey.random();
        assertEquals(key.value(), AccessKey.parse(key.value()).value());
        assertNull(AccessKey.parse("short"));
        assertNull(AccessKey.parse("ZZZZZZZZZZZZZZZZZZZZZZZZ"));
        assertNull(AccessKey.parse(null));
    }
}
