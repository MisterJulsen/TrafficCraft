/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.registry;

import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.ArgbDecoder;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.MaskDecoder;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;

public final class ModClientRegistries {
    private ModClientRegistries() {}

    public static final ArgbDecoder ARGB_DECODER = TextureDecoder.register(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "argb"), new ArgbDecoder());
    public static final MaskDecoder MASK_DECODER = TextureDecoder.register(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "mask"), new MaskDecoder());


    public static void init() {}
}
