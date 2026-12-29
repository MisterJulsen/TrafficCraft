/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.mixin;

import com.google.gson.JsonElement;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import de.mrjulsen.mcdragonlib.DragonLib;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.TextureAsset;
import de.mrjulsen.trafficcraft.data.texture.TextureType;
import dev.architectury.platform.Mod;
import dev.architectury.platform.Platform;
import net.minecraft.resources.RegistryDataLoader;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

import java.util.Optional;

@Mixin(RegistryDataLoader.class)
public abstract class RegistryDataLoaderMixin {

    @Unique
    private static final String trafficCraft$FILE = "file/";

    @ModifyExpressionValue(method = "loadRegistryContents", at = @At(value = "INVOKE", target = "Lcom/google/gson/JsonParser;parseReader(Ljava/io/Reader;)Lcom/google/gson/JsonElement;", remap = false))
    private static JsonElement trafficcraft$addPackName(JsonElement json, @Local(argsOnly = true) ResourceKey<?> registryKey, @Local ResourceLocation file, @Local Resource resource) {
        if (json.isJsonObject() && TextureType.getById(registryKey.location()).isPresent()) {
            json.getAsJsonObject().addProperty(TextureAsset.PACK_FIELD, trafficcraft$getPackName(resource.sourcePackId(), file.getNamespace()));
        }
        return json;
    }

    @Unique
    private static String trafficcraft$getPackName(String packId, String namespace) {
        if (packId.startsWith(trafficCraft$FILE)) {
            return packId.substring(trafficCraft$FILE.length());
        }
        return Platform.getOptionalMod(namespace).map(mod -> mod.getModId().equals(TrafficCraft.MOD_ID) ? "" : mod.getName()).orElse(namespace);
    }
}