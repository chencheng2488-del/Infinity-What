package com.bandybus.infwhat.botany;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Minimal B3 adapter contract; only registered seed items are accepted. */
public interface SeedAdapter {
    ResourceLocation id();

    boolean supports(ItemStack seed);

    int baseGrowthTicks(ItemStack seed);

    List<ItemStack> rollOutputs(ServerLevel level, ItemStack seed);
}
