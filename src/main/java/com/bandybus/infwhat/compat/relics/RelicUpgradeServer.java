package com.bandybus.infwhat.compat.relics;

import com.bandybus.infwhat.compat.CuriosCompat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.item.ModItems;
import com.bandybus.infwhat.item.RelicUpgradeTotemItem;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.fml.ModList;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Server-authoritative validation and consumption for the Relics upgrade totem. */
public final class RelicUpgradeServer {
    private static final int MAX_CANDIDATES = 64;
    private static final int[] XP_LEVEL_COSTS = {0, 1, 2, 4, 8, 16, 32, 64, 100};
    private static final Map<UUID, Long> LAST_SUCCESS = new HashMap<>();
    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private RelicUpgradeServer() {
    }

    public static int experienceLevelCost(int tier) {
        return tier >= 1 && tier < XP_LEVEL_COSTS.length ? XP_LEVEL_COSTS[tier] : 0;
    }

    public static void open(ServerPlayer player, int tier) {
        if (!ModList.get().isLoaded("relics")) {
            player.sendSystemMessage(Component.translatable("message.infwhat.relic_upgrade.no_relics"));
            return;
        }
        if (tier < 1 || tier > RelicUpgradeService.MAX_TIER) {
            return;
        }
        ModNetworking.sendRelicUpgradeOpen(player, tier, candidates(player, tier));
    }

    public static void select(ServerPlayer player, String key, int tier) {
        select(player, key, tier, Long.MIN_VALUE);
    }

    public static void select(ServerPlayer player, String key, int tier, long requestSequence) {
        if (!ModList.get().isLoaded("relics")
                || tier < 1 || tier > RelicUpgradeService.MAX_TIER) {
            return;
        }
        if (requestSequence != Long.MIN_VALUE) {
            Long previous = LAST_REQUEST.get(player.getUUID());
            if (previous != null && previous == requestSequence) {
                return;
            }
            LAST_REQUEST.put(player.getUUID(), requestSequence);
        }
        long now = player.level().getGameTime();
        int cooldown = InfinityWhatConfig.relicUpgradeCooldownTicks();
        Long last = LAST_SUCCESS.get(player.getUUID());
        if (cooldown > 0 && last != null && now - last < cooldown) {
            player.sendSystemMessage(Component.translatable(
                    "message.infwhat.relic_upgrade.cooldown", cooldown - (now - last)));
            return;
        }

        ItemStack relic = findStack(player, key);
        if (relic.isEmpty() || !RelicUpgradeService.isRelic(relic)
                || !RelicUpgradeService.canImproveWithTotem(player, relic, tier)) {
            player.sendSystemMessage(Component.translatable("message.infwhat.relic_upgrade.no_change"));
            return;
        }

        int xpCost = XP_LEVEL_COSTS[tier];
        if (player.experienceLevel < xpCost) {
            player.sendSystemMessage(Component.translatable(
                    "message.infwhat.relic_upgrade.no_xp", xpCost));
            return;
        }
        Item material = configuredMaterial();
        int materialCount = InfinityWhatConfig.relicUpgradeMaterialCount();
        if (material != Items.AIR && materialCount > 0
                && countMaterial(player, material) < materialCount) {
            player.sendSystemMessage(Component.translatable(
                    "message.infwhat.relic_upgrade.no_material",
                    new ItemStack(material).getHoverName(), materialCount));
            return;
        }
        ItemStack totem = findTotem(player, tier);
        if (totem.isEmpty()) {
            player.sendSystemMessage(Component.translatable("message.infwhat.relic_upgrade.no_totem"));
            return;
        }

        String relicName = relic.getHoverName().getString();
        if (!RelicUpgradeService.applyWithTotem(player, relic, tier)) {
            player.sendSystemMessage(Component.translatable("message.infwhat.relic_upgrade.no_change"));
            return;
        }
        totem.shrink(1);
        player.giveExperienceLevels(-xpCost);
        if (material != Items.AIR && materialCount > 0) {
            consumeMaterial(player, material, materialCount);
        }
        LAST_SUCCESS.put(player.getUUID(), now);
        player.sendSystemMessage(Component.translatable(
                "message.infwhat.relic_upgrade.success", relicName));
        player.inventoryMenu.broadcastChanges();
    }

    private static Item configuredMaterial() {
        ResourceLocation id = ResourceLocation.tryParse(InfinityWhatConfig.relicUpgradeMaterial());
        if (id == null) {
            return Items.AIR;
        }
        Item item = BuiltInRegistries.ITEM.get(id);
        return item == null ? Items.AIR : item;
    }

    private static int countMaterial(ServerPlayer player, Item material) {
        int have = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (!stack.isEmpty() && stack.is(material)) {
                have += stack.getCount();
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (!stack.isEmpty() && stack.is(material)) {
                have += stack.getCount();
            }
        }
        return have;
    }

    private static void consumeMaterial(ServerPlayer player, Item material, int amount) {
        for (ItemStack stack : player.getInventory().items) {
            if (amount <= 0) {
                break;
            }
            if (!stack.isEmpty() && stack.is(material)) {
                int take = Math.min(amount, stack.getCount());
                stack.shrink(take);
                amount -= take;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (amount <= 0) {
                break;
            }
            if (!stack.isEmpty() && stack.is(material)) {
                int take = Math.min(amount, stack.getCount());
                stack.shrink(take);
                amount -= take;
            }
        }
        player.getInventory().setChanged();
    }

    private static List<ModNetworking.RelicUpgradeOpenPayload.Candidate> candidates(
            ServerPlayer player, int tier) {
        List<ModNetworking.RelicUpgradeOpenPayload.Candidate> result = new ArrayList<>();
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            add(result, player, tier, "inv:items:" + i, player.getInventory().items.get(i));
        }
        for (int i = 0; i < player.getInventory().armor.size(); i++) {
            add(result, player, tier, "inv:armor:" + i, player.getInventory().armor.get(i));
        }
        for (int i = 0; i < player.getInventory().offhand.size(); i++) {
            add(result, player, tier, "inv:offhand:" + i, player.getInventory().offhand.get(i));
        }
        List<ItemStack> curios = CuriosCompat.equippedStacks(player);
        for (int i = 0; i < curios.size(); i++) {
            add(result, player, tier, "curios:" + i, curios.get(i));
        }
        return result;
    }

    private static void add(List<ModNetworking.RelicUpgradeOpenPayload.Candidate> result,
                            ServerPlayer player, int tier, String key, ItemStack stack) {
        if (result.size() >= MAX_CANDIDATES || !RelicUpgradeService.isRelic(stack)) {
            return;
        }
        result.add(new ModNetworking.RelicUpgradeOpenPayload.Candidate(
                key,
                BuiltInRegistries.ITEM.getKey(stack.getItem()).toString(),
                RelicUpgradeService.canImproveWithTotem(player, stack, tier)));
    }

    private static ItemStack findStack(ServerPlayer player, String key) {
        if (key.startsWith("curios:")) {
            return indexed(CuriosCompat.equippedStacks(player), key.substring("curios:".length()));
        }
        if (key.startsWith("inv:items:")) {
            return indexed(player.getInventory().items, key.substring("inv:items:".length()));
        }
        if (key.startsWith("inv:armor:")) {
            return indexed(player.getInventory().armor, key.substring("inv:armor:".length()));
        }
        if (key.startsWith("inv:offhand:")) {
            return indexed(player.getInventory().offhand, key.substring("inv:offhand:".length()));
        }
        return ItemStack.EMPTY;
    }

    private static ItemStack indexed(List<ItemStack> stacks, String index) {
        try {
            int slot = Integer.parseInt(index);
            return slot >= 0 && slot < stacks.size() ? stacks.get(slot) : ItemStack.EMPTY;
        } catch (NumberFormatException ignored) {
            return ItemStack.EMPTY;
        }
    }

    private static ItemStack findTotem(ServerPlayer player, int tier) {
        for (ItemStack stack : player.getInventory().items) {
            if (isTotemForTier(stack, tier)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().armor) {
            if (isTotemForTier(stack, tier)) {
                return stack;
            }
        }
        for (ItemStack stack : player.getInventory().offhand) {
            if (isTotemForTier(stack, tier)) {
                return stack;
            }
        }
        return ItemStack.EMPTY;
    }

    private static boolean isTotemForTier(ItemStack stack, int tier) {
        return !stack.isEmpty() && stack.getItem() instanceof RelicUpgradeTotemItem totem
                && totem.tier() == tier;
    }
}
