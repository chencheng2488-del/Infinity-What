package com.bandybus.infwhat.brewing;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.LingeringPotionItem;
import net.minecraft.world.item.PotionItem;
import net.minecraft.world.item.SplashPotionItem;

/** B4 tier-2 form transform: normal (0) < splash (1) < lingering (2); arrows are not potions. */
public final class PotionFormRules {
    public static final int NORMAL = 0;
    public static final int SPLASH = 1;
    public static final int LINGERING = 2;

    private PotionFormRules() {
    }

    public static int priority(ItemStack stack) {
        if (stack.getItem() instanceof SplashPotionItem) {
            return SPLASH;
        }
        if (stack.getItem() instanceof LingeringPotionItem) {
            return LINGERING;
        }
        if (stack.getItem() instanceof PotionItem) {
            return NORMAL;
        }
        return -1;
    }

    public static boolean canTransform(ItemStack stack) {
        return stack.is(Items.POTION) || stack.is(Items.SPLASH_POTION) || stack.is(Items.LINGERING_POTION);
    }

    public static int combinedPriority(ItemStack first, ItemStack second) {
        return Math.max(priority(first), priority(second));
    }

    public static ItemStack transform(ItemStack stack, int targetPriority) {
        int current = priority(stack);
        if (current < 0 || !canTransform(stack)
                || targetPriority < NORMAL || targetPriority > LINGERING || current == targetPriority) {
            return stack.copy();
        }
        Item target = switch (targetPriority) {
            case SPLASH -> Items.SPLASH_POTION;
            case LINGERING -> Items.LINGERING_POTION;
            default -> Items.POTION;
        };
        ItemStack result = new ItemStack(target, stack.getCount());
        if (stack.getTag() != null) {
            result.setTag(stack.getTag().copy());
        }
        return result;
    }
}
