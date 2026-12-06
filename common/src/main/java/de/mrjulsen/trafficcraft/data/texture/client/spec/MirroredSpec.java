/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.data.texture.client.spec;

import com.mojang.blaze3d.platform.NativeImage;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import de.mrjulsen.trafficcraft.data.texture.TextureRef;

import java.io.IOException;
import java.util.Map;
import java.util.Set;

public record MirroredSpec(ITextureSpec spec, Axis axis) implements ITextureSpec {

    public enum Axis {
        VERTICAL,
        HORIZONTAL,
        BOTH;

        public boolean isVertical() {
            return this == VERTICAL || this == BOTH;
        }

        public boolean isHorizontal() {
            return this == HORIZONTAL || this == BOTH;
        }
    }

    public MirroredSpec(ITextureSpec spec) {
        this(spec, Axis.VERTICAL);
    }

    @Override
    public Set<TextureRef<?>> dependencies() {
        return Set.copyOf(spec.dependencies());
    }

    @Override
    public NativeImage compile(Map<TextureRef<?>, TextureAsset<?>> assets) throws IOException {
        NativeImage img = spec.compile(assets);

        int w = img.getWidth();
        int h = img.getHeight();
        int colorMem = 0;

        if (axis.isVertical()) {
            for (int y = 0; y < h; y++) {
                for (int x = 0; x < w / 2; x++) {
                    colorMem = img.getPixelRGBA(x, y);
                    img.setPixelRGBA(x, y, img.getPixelRGBA(w - x - 1, y));
                    img.setPixelRGBA(w - x - 1, y, colorMem);
                }
            }
        }

        if (axis.isHorizontal()) {
            for (int y = 0; y < h / 2; y++) {
                for (int x = 0; x < w; x++) {
                    colorMem = img.getPixelRGBA(x, y);
                    img.setPixelRGBA(x, y, img.getPixelRGBA(x, h - y - 1));
                    img.setPixelRGBA(x, h - y - 1, colorMem);
                }
            }
        }

        return img;
    }
}
