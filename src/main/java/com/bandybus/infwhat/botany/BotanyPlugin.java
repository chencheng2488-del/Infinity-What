package com.bandybus.infwhat.botany;

import net.minecraft.world.item.ItemStack;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;

/** Minimal B3 plugin hook: optional items can affect growth without hard dependencies. */
public interface BotanyPlugin {
    boolean accepts(ItemStack stack);

    /** Multiplier applied to the configured base speed; 1.0 means no change. */
    double growthMultiplier(ItemStack stack);

    /** Optional environmental gate; returning false pauses growth without consuming inputs. */
    default boolean catalystConditions(Level level, BlockPos pos, ItemStack stack) {
        return true;
    }
}
