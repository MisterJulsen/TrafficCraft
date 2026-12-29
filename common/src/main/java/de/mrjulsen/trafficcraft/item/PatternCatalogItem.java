/*
 * TrafficCraft 1.20.1-DL3
 * Copyright (c) 2026 MrJulsen
 * SPDX-License-Identifier: LGPL-3.0-or-later
 */

package de.mrjulsen.trafficcraft.item;

import de.mrjulsen.mcdragonlib.client.gui.v2.window.DLScreen;
import de.mrjulsen.trafficcraft.client.screen.PatternCatalogWindow;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class PatternCatalogItem extends Item {
    public PatternCatalogItem(Properties properties) {
        super(properties
                .stacksTo(1)
        );
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand usedHand) {
        if (level.isClientSide()) {
            DLScreen.open(mgr -> new PatternCatalogWindow());
        }
        return InteractionResultHolder.consume(player.getItemInHand(usedHand));
    }
}
