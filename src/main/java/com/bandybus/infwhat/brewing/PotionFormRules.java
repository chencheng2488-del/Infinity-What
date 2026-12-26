package com.bandybus.infwhat.brewing;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** B4 tier-2 form transform: normal (0) < splash (1) < lingering (2); arrows are not potions. */
public final class PotionFormRules {
    public static final int NORMAL = 0;
    public static final int SPLASH = 1;
    public static final int LINGERING = 2;

    private PotionFormRules() {
    }

    public static int priority(ItemStack stack) {
        if (stack.is(Items.POTION)) {
            return NORMAL;
        }
        if (stack.is(Items.SPLASH_POTION)) {
            return SPLASH;
        }
        if (stack.is(Items.LINGERING_POTION)) {
            return LINGERING;
        }
        return -1;
    }

    public static int combinedPriority(ItemStack first, ItemStack second) {
        return Math.max(priority(first), priority(second));
    }

    public static ItemStack transform(ItemStack stack, int targetPriority) {
        int current = priority(stack);
        if (current < 0 || targetPriority < NORMAL || targetPriority > LINGERING || current == targetPriority) {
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
