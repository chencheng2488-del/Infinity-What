package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import cpw.mods.fml.common.eventhandler.SubscribeEvent;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.event.entity.living.LivingDropsEvent;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

/**
 * Applies Loot Studio overrides on 1.7.10.
 *
 * <p>1.7.10 has no loot-table system, so an override file would otherwise be inert. When
 * {@code config/infwhat-loot-studio/tables/<entity>.json} exists, the vanilla drops of that mob
 * are replaced by the table's first..n pools: weighted entry selection per roll and the
 * {@code minecraft:set_count} function with min/max counts. An empty pools array clears drops.
 * Entities without an override are left completely untouched.</p>
 */
public final class LootStudioDrops {

    private static final int MAX_ROLLS = 64;
    private static final int MAX_ENTRIES = 256;

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        EntityLivingBase entity = event != null ? event.entityLiving : null;
        if (entity == null || entity.worldObj == null || entity.worldObj.isRemote) {
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        String tableId = LootEntityRegistry.idOf(entity);
        if (tableId == null) {
            return;
        }
        Path file;
        String json;
        try {
            file = LootStudioService.overrideFile(server, tableId);
            if (!Files.isRegularFile(file)) {
                return;
            }
            json = LootStudioService.readString(file);
        } catch (Exception error) {
            return;
        }
        JsonObject root;
        JsonArray pools;
        try {
            JsonElement parsed = new JsonParser().parse(json);
            if (!parsed.isJsonObject()) {
                return;
            }
            root = parsed.getAsJsonObject();
            if (!root.has("pools") || !root.get("pools").isJsonArray()) {
                return;
            }
            pools = root.getAsJsonArray("pools");
        } catch (RuntimeException error) {
            InfinityWhat.LOGGER.warn("Infinity What: ignoring invalid Loot Studio table for "
                    + tableId + ": " + error.getMessage());
            return;
        }

        Random random = entity.worldObj.rand;
        // Only replace the drops once the table has been parsed successfully.
        event.drops.clear();
        for (int p = 0; p < pools.size(); p++) {
            JsonElement poolElement = pools.get(p);
            if (!poolElement.isJsonObject()) {
                continue;
            }
            JsonObject pool = poolElement.getAsJsonObject();
            JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                    ? pool.getAsJsonArray("entries") : new JsonArray();
            int rolls = rollCount(pool.get("rolls"), random);
            for (int roll = 0; roll < rolls; roll++) {
                JsonObject entry = chooseEntry(entries, random);
                if (entry == null) {
                    continue;
                }
                String type = string(entry, "type", "minecraft:item");
                if (!"minecraft:item".equals(type)) {
                    // empty / loot_table / alternatives: not representable on 1.7.10.
                    continue;
                }
                String name = string(entry, "name", null);
                if (name == null) {
                    continue;
                }
                Item item = LootItemRegistry.resolve(name);
                if (item == null) {
                    InfinityWhat.LOGGER.warn("Infinity What: Loot Studio item not found: "
                            + name + " (" + tableId + ")");
                    continue;
                }
                int count = entryCount(entry, random);
                if (count <= 0) {
                    continue;
                }
                ItemStack stack = new ItemStack(item, count);
                EntityItem drop = new EntityItem(entity.worldObj, entity.posX, entity.posY,
                        entity.posZ, stack);
                event.drops.add(drop);
            }
        }
    }

    private static int rollCount(JsonElement rolls, Random random) {
        if (rolls == null || rolls.isJsonNull()) {
            return 1;
        }
        try {
            if (rolls.isJsonPrimitive()) {
                return clamp((int) Math.round(rolls.getAsDouble()), 1, MAX_ROLLS);
            }
            if (rolls.isJsonObject()) {
                JsonObject range = rolls.getAsJsonObject();
                int min = range.has("min") ? Math.round(range.get("min").getAsFloat()) : 1;
                int max = range.has("max") ? Math.round(range.get("max").getAsFloat()) : min;
                return clamp(randomRange(random, min, max), 1, MAX_ROLLS);
            }
        } catch (RuntimeException ignored) {
            // Fall back to one roll.
        }
        return 1;
    }

    private static JsonObject chooseEntry(JsonArray entries, Random random) {
        int limit = Math.min(entries.size(), MAX_ENTRIES);
        double total = 0.0D;
        for (int i = 0; i < limit; i++) {
            JsonElement element = entries.get(i);
            if (element.isJsonObject()) {
                total += weight(element.getAsJsonObject());
            }
        }
        if (total <= 0.0D) {
            return null;
        }
        double pick = random.nextDouble() * total;
        for (int i = 0; i < limit; i++) {
            JsonElement element = entries.get(i);
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject entry = element.getAsJsonObject();
            pick -= weight(entry);
            if (pick < 0.0D) {
                return entry;
            }
        }
        return null;
    }

    private static double weight(JsonObject entry) {
        try {
            if (entry.has("weight") && entry.get("weight").isJsonPrimitive()) {
                return Math.max(0.0D, entry.get("weight").getAsDouble());
            }
        } catch (RuntimeException ignored) {
            // Default weight.
        }
        return 1.0D;
    }

    private static int entryCount(JsonObject entry, Random random) {
        int min = 1;
        int max = 1;
        try {
            if (entry.has("functions") && entry.get("functions").isJsonArray()) {
                JsonArray functions = entry.getAsJsonArray("functions");
                for (int i = 0; i < functions.size(); i++) {
                    JsonElement element = functions.get(i);
                    if (!element.isJsonObject()) {
                        continue;
                    }
                    JsonObject function = element.getAsJsonObject();
                    String functionName = string(function, "function", "");
                    if (!"minecraft:set_count".equals(functionName)
                            && !"set_count".equals(functionName)) {
                        continue;
                    }
                    JsonElement count = function.get("count");
                    if (count == null) {
                        continue;
                    }
                    if (count.isJsonPrimitive()) {
                        min = count.getAsInt();
                        max = min;
                    } else if (count.isJsonObject()) {
                        JsonObject range = count.getAsJsonObject();
                        min = range.has("min") ? range.get("min").getAsInt() : 1;
                        max = range.has("max") ? range.get("max").getAsInt() : min;
                    }
                }
            }
        } catch (RuntimeException ignored) {
            return 1;
        }
        return clamp(randomRange(random, min, max), 1, 64);
    }

    private static int randomRange(Random random, int min, int max) {
        if (max < min) {
            max = min;
        }
        if (max == min) {
            return min;
        }
        return min + random.nextInt(max - min + 1);
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static String string(JsonObject object, String key, String fallback) {
        if (!object.has(key) || !object.get(key).isJsonPrimitive()) {
            return fallback;
        }
        try {
            return object.get(key).getAsString();
        } catch (RuntimeException ignored) {
            return fallback;
        }
    }
}
