package com.duhonha.dynamusic.phoneremote;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QueryTest {

    @Test
    void decodesPairsAndKeepsTheFirstValue() {
        Map<String, String> values = Query.parse("k=ab%20c&do=mood&value=RAGED&k=other");
        assertEquals("ab c", values.get("k"));
        assertEquals("mood", values.get("do"));
        assertEquals("RAGED", values.get("value"));
    }

    @Test
    void emptyAndBrokenInputGiveNoValues() {
        assertTrue(Query.parse(null).isEmpty());
        assertTrue(Query.parse("").isEmpty());
        assertTrue(Query.parse("k=%zz").isEmpty());
    }

    @Test
    void keyWithoutValueIsEmptyString() {
        assertEquals("", Query.parse("flag").get("flag"));
    }
}
