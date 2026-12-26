package com.bandybus.infwhat.brewing;

import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;

import java.util.List;

/** B4 tier-3 pure mix rule: two potion bottles become one bottle with merged effects. */
public final class PotionMixer {
    private PotionMixer() {
    }

    public static ItemStack mix(ItemStack first, ItemStack second) {
        int firstPriority = PotionFormRules.priority(first);
        int secondPriority = PotionFormRules.priority(second);
        if (firstPriority < 0 || secondPriority < 0) {
            return ItemStack.EMPTY;
        }
        List<MobEffectInstance> merged = PotionEffectMerger.merge(
                PotionUtils.getMobEffects(first), PotionUtils.getMobEffects(second));
        ItemStack chosen = firstPriority >= secondPriority ? first : second;
        ItemStack result = new ItemStack(switch (Math.max(firstPriority, secondPriority)) {
            case PotionFormRules.SPLASH -> Items.SPLASH_POTION;
            case PotionFormRules.LINGERING -> Items.LINGERING_POTION;
            default -> Items.POTION;
        }, 1);
        if (chosen.getTag() != null) {
            result.setTag(chosen.getTag().copy());
        }
        PotionUtils.setPotion(result, Potions.EMPTY);
        PotionUtils.setCustomEffects(result, merged);
        return result;
    }
}
