/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.forge;

import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.TextureType;
import de.mrjulsen.trafficcraft.registry.ModDatapackRegistries;
import de.mrjulsen.trafficcraft.z.TrafficSignShapeDefinition;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.DataPackRegistryEvent;

@Mod.EventBusSubscriber(modid = TrafficCraft.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD)
public final class RegistryEvents {

    @SubscribeEvent
    public static void onNewDatapackRegistry(DataPackRegistryEvent.NewRegistry event) {
        TextureType.getAll().values().forEach(v -> register(event, v));

        event.dataPackRegistry(ModDatapackRegistries.TRAFFIC_SIGN_SHAPES, TrafficSignShapeDefinition.CODEC, TrafficSignShapeDefinition.CODEC);
    }

    private static <M> void register(DataPackRegistryEvent.NewRegistry event, TextureType<M> type) {
        event.dataPackRegistry(type.getRegistryKey(), type.getCodec(), type.getCodec());
    }
}