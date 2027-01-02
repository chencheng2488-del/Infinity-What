package com.bandybus.infwhat.botany;

import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/** Built-in and addon registration point for initial B3 speed plugins. */
public final class BotanyPlugins {
    private static final List<BotanyPlugin> PLUGINS = new ArrayList<>();

    static {
        register(new BotanyPlugin() {
            @Override
            public boolean accepts(ItemStack stack) {
                return !stack.isEmpty() && stack.is(ModItems.BOTANY_SPEED_UPGRADE.get());
            }

            @Override
            public double growthMultiplier(ItemStack stack) {
                return accepts(stack)
                        ? 1.0D + InfinityWhatConfig.botanySpeedUpgradeBonus() * stack.getCount() : 1.0D;
            }
        });
    }

    private BotanyPlugins() {
    }

    public static void register(BotanyPlugin plugin) {
        if (plugin != null && !PLUGINS.contains(plugin)) {
            PLUGINS.add(plugin);
        }
    }

    public static boolean accepts(ItemStack stack) {
        for (BotanyPlugin plugin : PLUGINS) {
            if (plugin.accepts(stack)) {
                return true;
            }
        }
        return false;
    }

    public static double growthMultiplier(ItemStack stack) {
        double multiplier = 1.0D;
        boolean matched = false;
        for (BotanyPlugin plugin : PLUGINS) {
            if (plugin.accepts(stack)) {
                matched = true;
                double factor = plugin.growthMultiplier(stack);
                if (Double.isFinite(factor) && factor > 0.0D) {
                    multiplier *= factor;
                }
            }
        }
        return matched ? multiplier : 1.0D;
    }

    public static boolean catalystConditions(Level level, BlockPos pos, ItemStack stack) {
        for (BotanyPlugin plugin : PLUGINS) {
            if (plugin.accepts(stack) && !plugin.catalystConditions(level, pos, stack)) {
                return false;
            }
        }
        return true;
    }
}
