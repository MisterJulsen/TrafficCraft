/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.util;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import de.mrjulsen.trafficcraft.z.TrafficSignShapeDefinition;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

public class BitMask {

    public static final char BIT_ON_CHAR = '#';
    public static final char BIT_OFF_CHAR = '.';
    public static final Codec<BitMask> CODEC = Codec.STRING.listOf().comapFlatMap(BitMask::parseBitMask, BitMask::bitMaskToLines);

    private final long[] words;
    private final int width;
    private final int height;

    public BitMask(int width, int height) {
        this.words = new long[(width * height + 63) >>> 6];
        this.width = width;
        this.height = height;
    }

    private int index(int x, int y) {
        if (x < 0 || x >= width || y < 0 || y >= height) {
            throw new IndexOutOfBoundsException("(" + x + ", " + y + ")");
        }
        return y * width + x;
    }

    public boolean get(int x, int y) {
        return get(index(x, y));
    }

    public boolean get(int i) {
        return (words[i >>> 6] & (1L << (i & 63))) != 0;
    }

    public void forEach(BiConsumer<Integer, Boolean> action) {
        for (int i = 0; i < length(); i++) {
            action.accept(i, (words[i >>> 6] & (1L << (i & 63))) != 0);
        }
    }

    public void set(int x, int y) {
        set(index(x, y));
    }

    public void set(int i) {
        words[i >>> 6] |= 1L << (i & 63);
    }

    public void clear(int x, int y) {
        clear(index(x, y));
    }

    public void clear(int i) {
        words[i >>> 6] &= ~(1L << (i & 63));
    }

    public void flip(int x, int y) {
        flip(index(x, y));
    }

    public void flip(int i) {
        words[i >>> 6] ^= 1L << (i & 63);
    }

    public void set(int x, int y, boolean value) {
        if (value) {
            set(x, y);
        } else {
            clear(x, y);
        }
    }

    public void fill(int from, int to, boolean value) {
        if (from < 0 || to > width * height || from > to) {
            throw new IndexOutOfBoundsException("from: " + from + ", to: " + to);
        }
        if (from == to) {
            return;
        }

        int start = from >>> 6;
        int end = (to - 1) >>> 6;

        long firstMask = -1L << from;
        long lastMask = -1L >>> -to;

        if (start == end) {
            apply(start, firstMask & lastMask, value);
            return;
        }

        apply(start, firstMask, value);
        long fullWord = value ? -1L : 0L;
        for (int i = start + 1; i < end; i++) {
            words[i] = fullWord;
        }
        apply(end, lastMask, value);
    }

    private void apply(int word, long mask, boolean value) {
        if (value) {
            words[word] |= mask;
        } else {
            words[word] &= ~mask;
        }
    }

    public int size() {
        int n = 0;
        for (long word : words) {
            n += Long.bitCount(word);
        }
        return n;
    }

    public int length() {
        return width * height;
    }



    public int height() {
        return height;
    }

    public int width() {
        return width;
    }





    private static List<String> bitMaskToLines(BitMask bitMask) {
        List<String> lines = new ArrayList<>(bitMask.height());
        for (int y = 0; y < bitMask.height(); y++) {
            StringBuilder sb = new StringBuilder();
            for (int x = 0; x < bitMask.width(); x++) {
                sb.append(bitMask.get(x, y) ? BIT_ON_CHAR : BIT_OFF_CHAR);
            }
            lines.add(sb.toString());
        }
        return lines;
    }

    private static DataResult<? extends BitMask> parseBitMask(List<String> lines) {
        if (lines.isEmpty() || lines.get(0).isEmpty()) {
            BitMask mask = new BitMask(1, 1);
            mask.set(0);
            return DataResult.success(mask);
        }

        BitMask mask = null;
        String line;
        char c;
        for (int y = 0; y < lines.size(); y++) {
            line = lines.get(y);
            if (y == 0) {
                mask = new BitMask(line.length(), lines.size());
            } else if (line.length() != mask.width()) {
                return DataResult.error(() -> "All lines must be the same length.");
            }
            for (int x = 0; x < mask.width(); x++) {
                c = line.charAt(x);
                if (c == BIT_ON_CHAR) {
                    mask.set(x, y);
                } else if (c != BIT_OFF_CHAR) {
                    final int dX = x;
                    final int dY = y;
                    final char dC = c;
                    return DataResult.error(() -> "Invalid char '" + dC + "' at (" + dX + ", " + dY + "). Only '" + BIT_ON_CHAR + "' (true) and '" + BIT_OFF_CHAR + "' (false) are allowed.");
                }
            }
        }
        return DataResult.success(mask);
    }
}