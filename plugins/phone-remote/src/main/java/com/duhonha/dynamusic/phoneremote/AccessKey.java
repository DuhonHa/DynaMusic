package com.duhonha.dynamusic.phoneremote;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.HexFormat;

final class AccessKey {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int BYTES = 12;

    private final String value;

    private AccessKey(String value) {
        this.value = value;
    }

    static AccessKey random() {
        byte[] bytes = new byte[BYTES];
        RANDOM.nextBytes(bytes);
        return new AccessKey(HexFormat.of().formatHex(bytes));
    }

    static AccessKey parse(String text) {
        if (text == null || !text.matches("[0-9a-f]{" + (BYTES * 2) + "}")) return null;
        return new AccessKey(text);
    }

    static AccessKey of(String value) {
        return new AccessKey(value);
    }

    String value() {
        return value;
    }

    boolean matches(String candidate) {
        if (candidate == null) return false;
        return MessageDigest.isEqual(value.getBytes(StandardCharsets.UTF_8),
                candidate.getBytes(StandardCharsets.UTF_8));
    }
}
