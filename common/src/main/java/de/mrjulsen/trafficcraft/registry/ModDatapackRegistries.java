/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.registry;

import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.z.TrafficSignShapeDefinition;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

public final class ModDatapackRegistries {
    private ModDatapackRegistries() {}

    public static final ResourceKey<Registry<TrafficSignShapeDefinition>> TRAFFIC_SIGN_SHAPES = ResourceKey.createRegistryKey(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "sign_shapes"));

}
