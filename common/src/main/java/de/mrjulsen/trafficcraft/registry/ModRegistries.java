package de.mrjulsen.trafficcraft.registry;

import de.mrjulsen.mcdragonlib.util.DLUtils;
import de.mrjulsen.trafficcraft.TrafficCraft;
import de.mrjulsen.trafficcraft.block.data.attachments.TrafficLightPostAttachment;
import de.mrjulsen.trafficcraft.block.data.attachments.TrafficSignPostAttachment;
import de.mrjulsen.trafficcraft.data.texture.TextureType;
import de.mrjulsen.trafficcraft.registry.builtin.PostAttachmentRegistry;
import de.mrjulsen.trafficcraft.z.TrafficSignMeta;

public final class ModRegistries {
    private ModRegistries() {}


    public static final TextureType<TrafficSignMeta> TRAFFIC_SIGN = TextureType.register(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "traffic_signs"), TrafficSignMeta.CODEC, () -> ModClientRegistries.ARGB_DECODER);


    public static final PostAttachmentRegistry.PostAttachmentRegistryObject<TrafficLightPostAttachment> TRAFFIC_LIGHT_POST_ATTACHMENT = PostAttachmentRegistry.register(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "traffic_light"), () -> ModBlocks.TRAFFIC_LIGHT.get().asItem(), TrafficLightPostAttachment::new);
    public static final PostAttachmentRegistry.PostAttachmentRegistryObject<TrafficSignPostAttachment> TRAFFIC_SIGN_POST_ATTACHMENT = PostAttachmentRegistry.register(DLUtils.resourceLocation(TrafficCraft.MOD_ID, "traffic_sign"), () -> ModBlocks.TRAFFIC_SIGN.get().asItem(), TrafficSignPostAttachment::new);


    public static void init() {
    }

}
