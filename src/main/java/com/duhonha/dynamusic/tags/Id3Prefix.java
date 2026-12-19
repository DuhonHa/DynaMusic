package com.duhonha.dynamusic.tags;

import java.io.IOException;

final class Id3Prefix {

    private static final int HEADER_BYTES = 10;
    private static final int FOOTER_BYTES = 10;
    private static final int FOOTER_FLAG = 0x10;
    private static final int SIZE_OFFSET = 6;

    private Id3Prefix() {
    }

    static long size(ByteSource source) throws IOException {
        long length = source.length();
        if (length < HEADER_BYTES) return 0;
        byte[] head = new byte[HEADER_BYTES];
        source.readAt(0, head, HEADER_BYTES);
        if (!Bytes.startsWith(head, 0, "ID3") || !Bytes.isSynchsafe(head, SIZE_OFFSET)) return 0;
        long size = HEADER_BYTES + Bytes.synchsafe32(head, SIZE_OFFSET);
        if ((head[5] & FOOTER_FLAG) != 0) size += FOOTER_BYTES;
        return size < length ? size : 0;
    }
}
