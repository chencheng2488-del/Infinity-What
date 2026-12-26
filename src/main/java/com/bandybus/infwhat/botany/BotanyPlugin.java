package com.bandybus.infwhat.botany;

import net.minecraft.world.item.ItemStack;

/** Minimal B3 plugin hook: optional items can affect growth without hard dependencies. */
public interface BotanyPlugin {
    boolean accepts(ItemStack stack);

    /** Multiplier applied to the configured base speed; 1.0 means no change. */
    double growthMultiplier(ItemStack stack);
}
