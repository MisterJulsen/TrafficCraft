/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.mixin;

import de.mrjulsen.trafficcraft.data.IBlockExtension;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.ServerPlayerGameMode;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayerGameMode.class)
public abstract class ServerPlayerGameModeMixin {

    @Accessor("level")
    abstract ServerLevel trafficcraft$level();

    @Accessor("player")
    abstract ServerPlayer trafficcraft$player();

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    public void trafficcraft$destroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Level level = trafficcraft$level();
        Player player = trafficcraft$player();
        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof IBlockExtension ext && ext.trafficcraft$onDestroyed(state, level, pos, player)) {
            cir.setReturnValue(false);
            cir.cancel();
        }
    }
}
