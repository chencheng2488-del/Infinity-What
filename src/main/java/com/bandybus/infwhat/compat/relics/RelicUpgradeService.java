package com.bandybus.infwhat.compat.relics;

import it.hurts.sskirillss.relics.api.relics.IRelicItem;
import it.hurts.sskirillss.relics.api.relics.data.AbilityData;
import it.hurts.sskirillss.relics.api.relics.data.RelicData;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;

/**
 * Data-side behavior of the eight Relics upgrade totem tiers.
 *
 * <p>No Relics type is loaded unless the optional mod is present: the public UI and item
 * code only reaches this class behind a ModList guard.</p>
 */
public final class RelicUpgradeService {
    public static final int MAX_TIER = 8;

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
        RelicData data = relic.getRelicData(player, stack);
        return switch (tier) {
            case 1, 2, 3, 4 -> data.getLevelingData().getLevel() < targetLevel(data, tier);
            case 5 -> data.getLevelingData().getRank() < maxRank(data)
                    || data.getLevelingData().getLevel() < data.calculateMaxLevel(maxRank(data));
            case 6 -> hasLockToOpen(data);
            case 7 -> hasResearchToComplete(data);
            case 8 -> hasQualityToImprove(data);
            default -> false;
        };
    }

    public static boolean apply(Player player, ItemStack stack, int tier) {
        if (!isRelic(stack) || tier < 1 || tier > MAX_TIER) {
            return false;
        }
        IRelicItem relic = (IRelicItem) stack.getItem();
        RelicData data = relic.getRelicData(player, stack);
        boolean changed = false;
        switch (tier) {
            case 1, 2, 3, 4 -> {
                int target = targetLevel(data, tier);
                int current = data.getLevelingData().getLevel();
                if (current < target) {
                    changed = data.getLevelingData().addLevel(target - current);
                }
            }
            case 5 -> {
                int maxRank = maxRank(data);
                if (data.getLevelingData().getRank() < maxRank) {
                    data.getLevelingData().setRank(maxRank);
                    changed = true;
                }
                int maxLevel = data.calculateMaxLevel(maxRank);
                if (data.getLevelingData().getLevel() < maxLevel) {
                    data.getLevelingData().setLevel(maxLevel);
                    changed = true;
                }
            }
            case 6 -> {
                for (String id : data.getAbilitiesData().getAbilityIDs()) {
                    AbilityData ability = data.getAbilitiesData().getAbilityData(id);
                    if (ability != null && ability.mayUnlock()) {
                        ability.getResearchData().setLockOpen(true);
                        changed = true;
                    }
                }
            }
            case 7 -> {
                for (String id : data.getAbilitiesData().getAbilityIDs()) {
                    AbilityData ability = data.getAbilitiesData().getAbilityData(id);
                    if (ability != null && ability.mayResearch()) {
                        ability.getResearchData().complete();
                        changed = true;
                    }
                }
            }
            case 8 -> {
                for (String id : data.getAbilitiesData().getAbilityIDs()) {
                    AbilityData ability = data.getAbilitiesData().getAbilityData(id);
                    if (ability == null || ability.getTemplate() == null) {
                        continue;
                    }
                    for (String stat : ability.getTemplate().getStats().keySet()) {
                        var statData = ability.getStatData(stat);
                        if (statData.getQuality() < statData.getMaxQuality()) {
                            statData.setInitialQuality(statData.getMaxQuality());
                            statData.setOverrideValue(null);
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

    private static int maxRank(RelicData data) {
        return data.getTemplate().getLeveling().getMaxRank();
    }

    private static int targetLevel(RelicData data, int tier) {
        int max = data.calculateMaxLevel();
        return Math.min(max, (int) Math.ceil(max * (tier * 25.0D / 100.0D)));
    }

    private static boolean hasLockToOpen(RelicData data) {
        for (String id : data.getAbilitiesData().getAbilityIDs()) {
            AbilityData ability = data.getAbilitiesData().getAbilityData(id);
            if (ability != null && ability.mayUnlock()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasResearchToComplete(RelicData data) {
        for (String id : data.getAbilitiesData().getAbilityIDs()) {
            AbilityData ability = data.getAbilitiesData().getAbilityData(id);
            if (ability != null && ability.mayResearch()) {
                return true;
            }
        }
        return false;
    }

    private static boolean hasQualityToImprove(RelicData data) {
        for (String id : data.getAbilitiesData().getAbilityIDs()) {
            AbilityData ability = data.getAbilitiesData().getAbilityData(id);
            if (ability == null || ability.getTemplate() == null) {
                continue;
            }
            for (String stat : ability.getTemplate().getStats().keySet()) {
                if (ability.getStatData(stat).getQuality() < data.getMaxQuality()) {
                    return true;
                }
            }
        }
        return false;
    }
}
