package com.bandybus.infwhat.brewing;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SplashPotionItem;
import net.minecraftforge.registries.ForgeRegistries;

import java.lang.reflect.Field;

/**
 * Temporary 1.20.1 compatibility hook. Forge has no default-component event here,
 * so adjust the private maxStackSize field of registered potion-like items at setup.
 * A mixin replacement can be introduced without changing the game-visible rule.
 */
public final class ModPotionStackSizes {
    private ModPotionStackSizes() {
    }

    public static void apply() {
        Field field = findField();
        if (field == null) {
            InfinityWhat.LOGGER.warn("Infinity What: could not find Item.maxStackSize; potion stacks stay at 64");
            return;
        }
        int changed = 0;
        for (Item item : ForgeRegistries.ITEMS) {
            if (item.getMaxStackSize() == 1 && isPotionLike(item)) {
                try {
                    field.setInt(item, 128);
                    changed++;
                } catch (Throwable error) {
                    InfinityWhat.LOGGER.warn("Infinity What: could not raise stack size for {}", item, error);
                    return;
                }
            }
        }
        InfinityWhat.LOGGER.info("Infinity What: raised potion stack size for {} items (potion max now {})",
                changed, net.minecraft.world.item.Items.POTION.getMaxStackSize());
    }

    private static boolean isPotionLike(Item item) {
        if (item instanceof PotionItem || item instanceof SplashPotionItem || item instanceof LingeringPotionItem) {
            return true;
        }
        for (Class<?> type = item.getClass(); type != null && type != Object.class; type = type.getSuperclass()) {
            String name = type.getSimpleName().toLowerCase();
            if (name.contains("potion") && !name.contains("arrow")) {
                return true;
            }
        }
        return false;
    }

    private static Field findField() {
        for (String name : new String[]{"maxStackSize", "f_41370_"}) {
            try {
                Field field = Item.class.getDeclaredField(name);
                field.setAccessible(true);
                return field;
            } catch (NoSuchFieldException ignored) {
            } catch (Throwable error) {
                InfinityWhat.LOGGER.warn("Infinity What: cannot access Item.{}", name, error);
            }
        }
        return null;
    }
}
