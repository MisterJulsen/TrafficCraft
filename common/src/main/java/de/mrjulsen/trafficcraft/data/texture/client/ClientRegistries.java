package de.mrjulsen.trafficcraft.data.texture.client;

import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.ArgbDecoder;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.MaskDecoder;
import de.mrjulsen.trafficcraft.data.texture.client.decoder.TextureDecoder;
import net.minecraft.resources.ResourceLocation;

public final class ClientRegistries {
    private ClientRegistries() {}

    public static final ArgbDecoder ARGB_DECODER = TextureDecoder.register(new ResourceLocation(TrafficCraft.MOD_ID, "argb"), new ArgbDecoder());
    public static final MaskDecoder MASK_DECODER = TextureDecoder.register(new ResourceLocation(TrafficCraft.MOD_ID, "mask"), new MaskDecoder());

    public static void init() {}
}
