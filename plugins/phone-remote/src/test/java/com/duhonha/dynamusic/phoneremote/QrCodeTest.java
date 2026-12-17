package com.duhonha.dynamusic.phoneremote;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QrCodeTest {

    @Test
    void reedSolomonMatchesTheStandardExample() {
        int[] data = {32, 91, 11, 120, 209, 114, 220, 77, 67, 64, 236, 17, 236, 17, 236, 17};
        int[] expected = {196, 35, 39, 119, 235, 215, 231, 226, 93, 23};
        byte[] bytes = new byte[data.length];
        for (int i = 0; i < data.length; i++) bytes[i] = (byte) data[i];
        byte[] ecc = ReedSolomon.remainder(bytes, bytes.length, ReedSolomon.divisor(expected.length));
        int[] actual = new int[ecc.length];
        for (int i = 0; i < ecc.length; i++) actual[i] = ecc[i] & 0xFF;
        assertArrayEquals(expected, actual);
    }

    @Test
    void capacityTablesMatchTheStandard() {
        assertEquals(26, QrCode.rawCodewords(1));
        assertEquals(100, QrCode.rawCodewords(4));
        assertEquals(346, QrCode.rawCodewords(10));
        assertEquals(16, QrCode.dataCodewords(1));
        assertEquals(64, QrCode.dataCodewords(4));
        assertEquals(216, QrCode.dataCodewords(10));
    }

    @Test
    void phoneLinkFitsInASmallCode() {
        QrCode qr = QrCode.encode("http://192.168.100.200:65535/?k=0123456789abcdef01234567");
        assertEquals(4, qr.version());
        assertEquals(33, qr.size());
    }

    @Test
    void finderPatternsAreInTheCorners() {
        QrCode qr = QrCode.encode("hello");
        int last = qr.size() - 1;
        for (int[] corner : new int[][] {{0, 0}, {last - 6, 0}, {0, last - 6}}) {
            int x = corner[0];
            int y = corner[1];
            assertTrue(qr.dark(x, y));
            assertTrue(qr.dark(x + 6, y + 6));
            assertFalse(qr.dark(x + 1, y + 1));
            assertTrue(qr.dark(x + 3, y + 3));
        }
        assertTrue(qr.dark(8, qr.size() - 8));
    }

    @Test
    void tooLongTextIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> QrCode.encode("x".repeat(300)));
    }
}
