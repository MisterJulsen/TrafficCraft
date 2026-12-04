/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.data.texture.client;

import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

public final class TextureCacheReloadListener implements ResourceManagerReloadListener {

    public static final TextureCacheReloadListener INSTANCE = new TextureCacheReloadListener();

    private TextureCacheReloadListener() {
    }

    @Override
    public void onResourceManagerReload(ResourceManager resourceManager) {
        TextureCache.INSTANCE.reload();
    }
}
