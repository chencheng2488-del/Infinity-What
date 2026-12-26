package com.bandybus.infwhat.compat.relics;

import it.hurts.sskirillss.relics.items.relics.base.IRelicItem;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.AbilityData;
import it.hurts.sskirillss.relics.items.relics.base.data.leveling.StatData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

import java.util.Map;

/**
 * Data-side behavior of the six 1.20.1 Relics upgrade totem tiers.
 *
 * <p>No Relics type is loaded unless the optional mod is present: the public UI and item
 * code only reaches this class behind a ModList guard.</p>
 */
public final class RelicUpgradeService {
    public static final int MAX_TIER = 6;

    private RelicUpgradeService() {
    }

    public static boolean isRelic(ItemStack stack) {
        return !stack.isEmpty() && stack.getItem() instanceof IRelicItem;
    }

    /** A higher totem also performs every lower tier on the same relic. */
    public static boolean canImproveWithTotem(Player player, ItemStack stack, int tier) {
        for (int step = 1; step <= Math.min(tier, MAX_TIER); step++) {
            if (canImprove(player, stack, step)) {
                return true;
            }
        }
        return false;
    }

    public static boolean applyWithTotem(Player player, ItemStack stack, int tier) {
        boolean changed = false;
        for (int step = 1; step <= Math.min(tier, MAX_TIER); step++) {
            changed |= apply(player, stack, step);
        }
        return changed;
    }

    public static boolean canImprove(Player player, ItemStack stack, int tier) {
        if (!isRelic(stack) || tier < 1 || tier > MAX_TIER) {
            return false;
        }
        IRelicItem relic = (IRelicItem) stack.getItem();
        int level = relic.getLevel(stack);
        return switch (tier) {
            case 1, 2, 3, 4 -> level < targetLevel(relic, tier);
            case 5 -> hasAbilityToUpgrade(relic, stack);
            case 6 -> hasQualityToImprove(relic, stack);
            default -> false;
        };
    }

    public static boolean apply(Player player, ItemStack stack, int tier) {
        if (!isRelic(stack) || tier < 1 || tier > MAX_TIER) {
            return false;
        }
        IRelicItem relic = (IRelicItem) stack.getItem();
        boolean changed = false;
        switch (tier) {
            case 1, 2, 3, 4 -> {
                int current = relic.getLevel(stack);
                int target = targetLevel(relic, tier);
                if (current < target) {
                    // Relics' addLevel also grants the normal shared ability points.
                    relic.addLevel(stack, target - current);
                    changed = relic.getLevel(stack) > current;
                }
            }
            case 5 -> {
                for (Map.Entry<String, AbilityData> entry : relic.getAbilitiesData().getAbilities().entrySet()) {
                    AbilityData ability = entry.getValue();
                    int max = maxAbilityPoints(relic, ability);
                    if (max > 0 && relic.getAbilityPoints(stack, entry.getKey()) < max) {
                        // Upgrade levels are set directly; shared points stay untouched.
                        relic.setAbilityPoints(stack, entry.getKey(), max);
                        changed = true;
                    }
                }
            }
            case 6 -> {
                for (String ability : relic.getAbilitiesData().getAbilities().keySet()) {
                    for (String stat : relic.getAbilityData(ability).getStats().keySet()) {
                        StatData statData = relic.getStatData(ability, stat);
                        if (relic.getStatQuality(stack, ability, stat) < relic.getMaxQuality()) {
                            relic.setAbilityValue(stack, ability, stat, statData.getInitialValue().getValue());
                            changed = true;
                        }
                    }
                }
            }
            default -> {
            }
        }
        return changed;
    }

    private static int targetLevel(IRelicItem relic, int tier) {
        int max = relic.getLevelingData().getMaxLevel();
        return Math.min(max, (int) Math.ceil(max * (tier * 25.0D / 100.0D)));
    }

    private static int maxAbilityPoints(IRelicItem relic, AbilityData ability) {
        if (ability.getStats().isEmpty()) {
            return 0;
        }
        int max = ability.getMaxLevel();
        if (max < 0) {
            max = relic.getLevelingData().getMaxLevel() / Math.max(1, ability.getRequiredPoints());
        }
        return Math.max(0, max);
    }

    private static boolean hasAbilityToUpgrade(IRelicItem relic, ItemStack stack) {
        for (Map.Entry<String, AbilityData> entry : relic.getAbilitiesData().getAbilities().entrySet()) {
            int max = maxAbilityPoints(relic, entry.getValue());
            if (max > 0 && relic.getAbilityPoints(stack, entry.getKey()) < max) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasQualityToImprove(IRelicItem relic, ItemStack stack) {
        for (String ability : relic.getAbilitiesData().getAbilities().keySet()) {
            for (String stat : relic.getAbilityData(ability).getStats().keySet()) {
                if (relic.getStatQuality(stack, ability, stat) < relic.getMaxQuality()) {
                    return true;
                }
            }
        }
        return false;
    }
}
