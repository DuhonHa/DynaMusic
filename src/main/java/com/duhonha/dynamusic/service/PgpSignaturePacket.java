package com.duhonha.dynamusic.service;

import java.util.Arrays;
import java.util.Optional;

record PgpSignaturePacket(int signatureType, int publicKeyAlgorithm, int hashAlgorithm,
                          byte[] hashedPortion, byte[] signatureValue) {

    private static final int SIGNATURE_TAG = 2;
    private static final int VERSION_4 = 4;
    private static final int FIXED_HEADER = 6;

    static Optional<PgpSignaturePacket> parse(byte[] packet) {
        try {
            return Optional.ofNullable(read(packet));
        } catch (RuntimeException e) {
            return Optional.empty();
        }
    }

    private static PgpSignaturePacket read(byte[] d) {
        int first = d[0] & 0xff;
        if ((first & 0x80) == 0) return null;
        int tag;
        int pos;
        int length;
        if ((first & 0x40) != 0) {
            tag = first & 0x3f;
            int l1 = d[1] & 0xff;
            if (l1 < 192) {
                length = l1;
                pos = 2;
            } else if (l1 < 224) {
                length = ((l1 - 192) << 8) + (d[2] & 0xff) + 192;
                pos = 3;
            } else if (l1 == 255) {
                length = int32(d, 2);
                pos = 6;
            } else {
                return null;
            }
        } else {
            tag = (first >> 2) & 0x0f;
            int lengthType = first & 0x03;
            if (lengthType == 0) {
                length = d[1] & 0xff;
                pos = 2;
            } else if (lengthType == 1) {
                length = int16(d, 1);
                pos = 3;
            } else if (lengthType == 2) {
                length = int32(d, 1);
                pos = 5;
            } else {
                return null;
            }
        }
        if (tag != SIGNATURE_TAG || length < 0 || pos + length > d.length) return null;
        int start = pos;
        if ((d[pos] & 0xff) != VERSION_4) return null;
        int type = d[pos + 1] & 0xff;
        int keyAlgorithm = d[pos + 2] & 0xff;
        int hashAlgorithm = d[pos + 3] & 0xff;
        int hashedLength = int16(d, pos + 4);
        int hashedEnd = start + FIXED_HEADER + hashedLength;
        byte[] hashed = Arrays.copyOfRange(d, start, hashedEnd);
        int unhashedLength = int16(d, hashedEnd);
        int mpi = hashedEnd + 2 + unhashedLength + 2;
        int bits = int16(d, mpi);
        int bytes = (bits + 7) / 8;
        if (mpi + 2 + bytes > start + length) return null;
        byte[] value = Arrays.copyOfRange(d, mpi + 2, mpi + 2 + bytes);
        return new PgpSignaturePacket(type, keyAlgorithm, hashAlgorithm, hashed, value);
    }

    private static int int16(byte[] d, int at) {
        return ((d[at] & 0xff) << 8) | (d[at + 1] & 0xff);
    }

    private static int int32(byte[] d, int at) {
        return ((d[at] & 0xff) << 24) | ((d[at + 1] & 0xff) << 16) | ((d[at + 2] & 0xff) << 8) | (d[at + 3] & 0xff);
    }
}
