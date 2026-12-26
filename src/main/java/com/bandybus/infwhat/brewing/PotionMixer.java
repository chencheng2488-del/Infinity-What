package com.bandybus.infwhat.brewing;

import net.minecraft.core.component.DataComponents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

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
        List<MobEffectInstance> firstEffects = effects(first);
        List<MobEffectInstance> secondEffects = effects(second);
        List<MobEffectInstance> merged = PotionEffectMerger.merge(firstEffects, secondEffects);
        ItemStack chosen = firstPriority >= secondPriority ? first : second;
        PotionContents chosenContents = chosen.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        Item outputItem = switch (Math.max(firstPriority, secondPriority)) {
            case PotionFormRules.SPLASH -> Items.SPLASH_POTION;
            case PotionFormRules.LINGERING -> Items.LINGERING_POTION;
            default -> Items.POTION;
        };
        ItemStack result = new ItemStack(outputItem, 1);
        result.applyComponents(chosen.getComponentsPatch());
        result.set(DataComponents.POTION_CONTENTS,
                new PotionContents(Optional.empty(), chosenContents.customColor(), merged));
        return result;
    }

    private static List<MobEffectInstance> effects(ItemStack stack) {
        PotionContents contents = stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY);
        List<MobEffectInstance> effects = new ArrayList<>();
        for (MobEffectInstance effect : contents.getAllEffects()) {
            effects.add(effect);
        }
        return effects;
    }
}
