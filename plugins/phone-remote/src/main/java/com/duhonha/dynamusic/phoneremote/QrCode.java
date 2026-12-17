package com.duhonha.dynamusic.phoneremote;

import java.nio.charset.StandardCharsets;

final class QrCode {

    private static final int MAX_VERSION = 10;
    private static final int[] ECC_PER_BLOCK = {0, 10, 16, 26, 18, 24, 16, 18, 22, 22, 26};
    private static final int[] BLOCKS = {0, 1, 1, 1, 2, 2, 4, 4, 4, 5, 5};
    private static final int FORMAT_ECC_M = 0;
    private static final int MASKS = 8;

    private final int version;
    private final int size;
    private final boolean[][] modules;
    private final boolean[][] function;

    private QrCode(int version) {
        this.version = version;
        this.size = version * 4 + 17;
        this.modules = new boolean[size][size];
        this.function = new boolean[size][size];
    }

    static QrCode encode(String text) {
        byte[] data = text.getBytes(StandardCharsets.UTF_8);
        for (int version = 1; version <= MAX_VERSION; version++) {
            int countBits = version < 10 ? 8 : 16;
            if (4 + countBits + data.length * 8 <= dataCodewords(version) * 8) {
                QrCode qr = new QrCode(version);
                qr.build(qr.codewords(data, countBits));
                return qr;
            }
        }
        throw new IllegalArgumentException("Text too long for a QR code: " + data.length + " bytes");
    }

    int size() {
        return size;
    }

    int version() {
        return version;
    }

    boolean dark(int x, int y) {
        return x >= 0 && y >= 0 && x < size && y < size && modules[y][x];
    }

    private void build(byte[] codewords) {
        drawFunctionPatterns();
        drawCodewords(codewords);
        int best = 0;
        int bestPenalty = Integer.MAX_VALUE;
        for (int mask = 0; mask < MASKS; mask++) {
            applyMask(mask);
            drawFormat(mask);
            int penalty = penalty();
            if (penalty < bestPenalty) {
                best = mask;
                bestPenalty = penalty;
            }
            applyMask(mask);
        }
        applyMask(best);
        drawFormat(best);
    }

    private byte[] codewords(byte[] data, int countBits) {
        int capacity = dataCodewords(version) * 8;
        BitBuffer bits = new BitBuffer(capacity);
        bits.append(0b0100, 4);
        bits.append(data.length, countBits);
        for (byte b : data) bits.append(b & 0xFF, 8);
        bits.append(0, Math.min(4, capacity - bits.length()));
        bits.append(0, (8 - bits.length() % 8) % 8);
        for (int pad = 0xEC; bits.length() < capacity; pad ^= 0xEC ^ 0x11) bits.append(pad, 8);
        return interleave(bits.toBytes());
    }

    private byte[] interleave(byte[] data) {
        int blocks = BLOCKS[version];
        int eccLen = ECC_PER_BLOCK[version];
        int raw = rawCodewords(version);
        int shortBlocks = blocks - raw % blocks;
        int shortLen = raw / blocks;
        byte[][] split = new byte[blocks][];
        byte[] divisor = ReedSolomon.divisor(eccLen);
        for (int i = 0, k = 0; i < blocks; i++) {
            int dataLen = shortLen - eccLen + (i < shortBlocks ? 0 : 1);
            byte[] block = new byte[shortLen + 1];
            System.arraycopy(data, k, block, 0, dataLen);
            k += dataLen;
            byte[] ecc = ReedSolomon.remainder(block, dataLen, divisor);
            System.arraycopy(ecc, 0, block, shortLen + 1 - eccLen, eccLen);
            split[i] = block;
        }
        byte[] result = new byte[raw];
        int n = 0;
        for (int i = 0; i <= shortLen; i++) {
            for (int j = 0; j < blocks; j++) {
                if (i != shortLen - eccLen || j >= shortBlocks) result[n++] = split[j][i];
            }
        }
        return result;
    }

    private void drawFunctionPatterns() {
        for (int i = 0; i < size; i++) {
            set(6, i, i % 2 == 0);
            set(i, 6, i % 2 == 0);
        }
        finder(3, 3);
        finder(size - 4, 3);
        finder(3, size - 4);
        int[] align = alignmentPositions();
        int last = align.length - 1;
        for (int i = 0; i < align.length; i++) {
            for (int j = 0; j < align.length; j++) {
                boolean corner = i == 0 && j == 0 || i == 0 && j == last || i == last && j == 0;
                if (!corner) alignment(align[i], align[j]);
            }
        }
        drawFormat(0);
        drawVersion();
    }

    private void finder(int cx, int cy) {
        for (int dy = -4; dy <= 4; dy++) {
            for (int dx = -4; dx <= 4; dx++) {
                int dist = Math.max(Math.abs(dx), Math.abs(dy));
                int x = cx + dx;
                int y = cy + dy;
                if (x >= 0 && y >= 0 && x < size && y < size) set(x, y, dist != 2 && dist != 4);
            }
        }
    }

    private void alignment(int cx, int cy) {
        for (int dy = -2; dy <= 2; dy++) {
            for (int dx = -2; dx <= 2; dx++) set(cx + dx, cy + dy, Math.max(Math.abs(dx), Math.abs(dy)) != 1);
        }
    }

    private int[] alignmentPositions() {
        if (version == 1) return new int[0];
        int count = version / 7 + 2;
        int step = (version * 4 + count * 2 + 1) / (count * 2 - 2) * 2;
        int[] result = new int[count];
        result[0] = 6;
        for (int i = count - 1, pos = size - 7; i >= 1; i--, pos -= step) result[i] = pos;
        return result;
    }

    private void drawFormat(int mask) {
        int data = FORMAT_ECC_M << 3 | mask;
        int rem = data;
        for (int i = 0; i < 10; i++) rem = (rem << 1) ^ ((rem >>> 9) * 0x537);
        int bits = (data << 10 | rem) ^ 0x5412;
        for (int i = 0; i <= 5; i++) set(8, i, bit(bits, i));
        set(8, 7, bit(bits, 6));
        set(8, 8, bit(bits, 7));
        set(7, 8, bit(bits, 8));
        for (int i = 9; i < 15; i++) set(14 - i, 8, bit(bits, i));
        for (int i = 0; i < 8; i++) set(size - 1 - i, 8, bit(bits, i));
        for (int i = 8; i < 15; i++) set(8, size - 15 + i, bit(bits, i));
        set(8, size - 8, true);
    }

    private void drawVersion() {
        if (version < 7) return;
        int rem = version;
        for (int i = 0; i < 12; i++) rem = (rem << 1) ^ ((rem >>> 11) * 0x1F25);
        int bits = version << 12 | rem;
        for (int i = 0; i < 18; i++) {
            int a = size - 11 + i % 3;
            int b = i / 3;
            set(a, b, bit(bits, i));
            set(b, a, bit(bits, i));
        }
    }

    private void drawCodewords(byte[] data) {
        int i = 0;
        for (int right = size - 1; right >= 1; right -= 2) {
            if (right == 6) right = 5;
            for (int vert = 0; vert < size; vert++) {
                for (int j = 0; j < 2; j++) {
                    int x = right - j;
                    boolean upward = ((right + 1) & 2) == 0;
                    int y = upward ? size - 1 - vert : vert;
                    if (!function[y][x] && i < data.length * 8) {
                        modules[y][x] = bit(data[i >>> 3], 7 - (i & 7));
                        i++;
                    }
                }
            }
        }
    }

    private void applyMask(int mask) {
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                if (!function[y][x] && masked(mask, x, y)) modules[y][x] = !modules[y][x];
            }
        }
    }

    private static boolean masked(int mask, int x, int y) {
        return switch (mask) {
            case 0 -> (x + y) % 2 == 0;
            case 1 -> y % 2 == 0;
            case 2 -> x % 3 == 0;
            case 3 -> (x + y) % 3 == 0;
            case 4 -> (x / 3 + y / 2) % 2 == 0;
            case 5 -> x * y % 2 + x * y % 3 == 0;
            case 6 -> (x * y % 2 + x * y % 3) % 2 == 0;
            default -> ((x + y) % 2 + x * y % 3) % 2 == 0;
        };
    }

    private int penalty() {
        int result = 0;
        int dark = 0;
        for (int a = 0; a < size; a++) {
            result += runPenalty(a, true) + runPenalty(a, false);
            for (int b = 0; b < size; b++) {
                if (modules[a][b]) dark++;
                if (a + 1 < size && b + 1 < size) {
                    boolean c = modules[a][b];
                    if (c == modules[a][b + 1] && c == modules[a + 1][b] && c == modules[a + 1][b + 1]) result += 3;
                }
            }
        }
        int total = size * size;
        int k = (Math.abs(dark * 20 - total * 10) + total - 1) / total - 1;
        return result + Math.max(0, k) * 10;
    }

    private int runPenalty(int line, boolean row) {
        int result = 0;
        int run = 0;
        boolean color = false;
        for (int i = 0; i < size; i++) {
            boolean c = row ? modules[line][i] : modules[i][line];
            if (i > 0 && c == color) {
                run++;
                if (run == 5) result += 3;
                else if (run > 5) result++;
            } else {
                color = c;
                run = 1;
            }
        }
        return result;
    }

    private void set(int x, int y, boolean dark) {
        modules[y][x] = dark;
        function[y][x] = true;
    }

    private static boolean bit(int value, int index) {
        return ((value >>> index) & 1) != 0;
    }

    static int rawCodewords(int version) {
        int result = (16 * version + 128) * version + 64;
        if (version >= 2) {
            int align = version / 7 + 2;
            result -= (25 * align - 10) * align - 55;
            if (version >= 7) result -= 36;
        }
        return result / 8;
    }

    static int dataCodewords(int version) {
        return rawCodewords(version) - ECC_PER_BLOCK[version] * BLOCKS[version];
    }
}
