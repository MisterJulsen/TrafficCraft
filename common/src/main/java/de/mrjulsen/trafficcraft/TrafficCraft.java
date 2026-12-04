package de.mrjulsen.trafficcraft;

import de.mrjulsen.trafficcraft.data.texture.Registries;
import de.mrjulsen.trafficcraft.registry.*;
import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import de.mrjulsen.trafficcraft.client.screen.menu.ModMenuTypes;
import de.mrjulsen.trafficcraft.data.AgingManager;
import de.mrjulsen.trafficcraft.data.texture.TextureNetwork;
import de.mrjulsen.trafficcraft.init.ClientInitWrapper;
import de.mrjulsen.trafficcraft.init.ServerInit;
import de.mrjulsen.trafficcraft.world.ModWorldGen;
import dev.architectury.platform.Platform;
import net.fabricmc.api.EnvType;

public final class TrafficCraft {
    public static final String MOD_ID = "trafficcraft";
    public static final String MOD_NAME = "TrafficCraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static void init() {
        ServerInit.init();
        if (Platform.getEnv() == EnvType.CLIENT) {
            ClientInitWrapper.init();
            AgingManager.init();
        }

        /*
        PlayerEvent.PLAYER_JOIN.register(player -> {
            Registry<TextureDefinition<?>> registry = Registries.TRAFFIC_SIGN.getRegistry(player.level().registryAccess());
            for (var v : registry.entrySet()) {
                System.out.println("REGISTRERED: " + v.getKey().location() + ", " + v.getValue().source() + ", " + v.getValue());
            }
        });

         */

        ModBlocks.register();
        ModItems.register();
        ModBlockEntities.register();
        ModMenuTypes.register();
        ModNetworkManager.init();
        ModCreativeModeTab.init();
        ModWorldGen.init();
        ModItemTags.init();
        ModBlockTags.init();
        ModRegistries.init();

        //TextureNetwork.init(TextureNetwork::canSave);
        // TODO Replaces the line above once everything uses the new texture system.
        TextureNetwork.init(TextureNetwork::canSave);

        Registries.init();
        //ModLoadingContext.get().registerConfig(ModConfig.Type.COMMON, ModCommonConfig.SPEC, MOD_ID + "-common.toml");
        CrossPlatform.registerConfig();


        //ReloadListenerRegistry.register(PackType.SERVER_DATA, TrafficSignLoader.INSTANCE);
    }
}
