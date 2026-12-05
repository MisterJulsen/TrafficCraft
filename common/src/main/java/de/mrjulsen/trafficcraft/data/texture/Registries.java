package de.mrjulsen.trafficcraft.data.texture;

import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.client.ClientRegistries;
import de.mrjulsen.trafficcraft.z.TrafficSignMeta;
import net.minecraft.resources.ResourceLocation;

public final class Registries {
    private Registries() {}

    public static final TextureType<TrafficSignMeta> TRAFFIC_SIGN = TextureType.register(new ResourceLocation(TrafficCraft.MOD_ID, "traffic_signs"), TrafficSignMeta.CODEC, ClientRegistries.ARGB_DECODER);

    public static void init() {}
}
