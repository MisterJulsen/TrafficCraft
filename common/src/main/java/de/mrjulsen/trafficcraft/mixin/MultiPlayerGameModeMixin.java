/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.mixin;

import de.mrjulsen.trafficcraft.data.IBlockExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
public abstract class MultiPlayerGameModeMixin {

    @Inject(method = "destroyBlock", at = @At("HEAD"), cancellable = true)
    public void trafficcraft$destroyBlock(BlockPos pos, CallbackInfoReturnable<Boolean> cir) {
        Level level = Minecraft.getInstance().level;
        Player player = Minecraft.getInstance().player;
        BlockState state = level.getBlockState(pos);

        if (state.getBlock() instanceof IBlockExtension ext && ext.trafficcraft$onDestroyed(state, level, pos, player)) {
            cir.setReturnValue(false);
            cir.cancel();
        }
    }
}
