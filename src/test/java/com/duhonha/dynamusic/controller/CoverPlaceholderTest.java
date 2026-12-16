package com.duhonha.dynamusic.controller;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;

import static org.junit.jupiter.api.Assertions.assertTrue;

class CoverPlaceholderTest {

    @Test
    void thePlaceholderImageIsBundled() throws IOException {
        try (InputStream in = CoverPlaceholder.resource().openStream()) {
            assertTrue(in.readAllBytes().length > 0);
        }
    }
}
