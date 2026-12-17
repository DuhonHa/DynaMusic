package com.duhonha.dynamusic.phoneremote;

final class BitBuffer {

    private final byte[] bytes;
    private int length;

    BitBuffer(int capacityBits) {
        this.bytes = new byte[(capacityBits + 7) / 8];
    }

    void append(int value, int count) {
        for (int i = count - 1; i >= 0; i--) {
            if (((value >>> i) & 1) != 0) bytes[length >>> 3] |= (byte) (0x80 >>> (length & 7));
            length++;
        }
    }

    int length() {
        return length;
    }

    byte[] toBytes() {
        return bytes.clone();
    }
}
