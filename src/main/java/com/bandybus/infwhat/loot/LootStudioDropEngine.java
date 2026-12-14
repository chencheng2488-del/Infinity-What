package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.item.EntityItem;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.event.entity.living.LivingDropsEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/**
 * Runtime loot-table overrides for 1.8.x.
 *
 * <p>1.8 has no {@code LootTableManager}, so the JSON files written by the Loot Studio
 * ({@code world/data/loot_tables/<namespace>/<path>.json}) would otherwise do nothing.
 * This engine reads the override for the dying mob and replaces its drops. Supported
 * entry types: item, empty, loot_table, alternatives, group and sequence; supported
 * functions: set_count, set_data, looting_enchant; supported conditions: random_chance,
 * random_chance_with_looting, killed_by_player and inverted. Unknown conditions pass,
 * which keeps imported complex tables usable.</p>
 */
public final class LootStudioDropEngine {

    private static final int MAX_DEPTH = 8;
    private static final int MAX_ITEMS = 256;
    private static final int MAX_ROLLS = 64;
    private static final int MAX_WEIGHT = 1000000;

    @SubscribeEvent
    public void onLivingDrops(LivingDropsEvent event) {
        if (event == null || event.entityLiving == null
                || event.entityLiving.worldObj == null
                || event.entityLiving.worldObj.isRemote) {
            return;
        }
        Entity entity = event.entityLiving;
        String name = LootStudioCompat.entityId(entity);
        if (name == null) {
            return;
        }
        ResourceLocation tableId = LootStudioCompat.defaultLootTable(name);
        if (tableId == null) {
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        Path file;
        try {
            file = LootStudioService.overrideFile(server, tableId);
        } catch (Exception error) {
            return;
        }
        if (file == null || !Files.isRegularFile(file)) {
            return;
        }
        try {
            String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (json.length() > LootStudioService.MAX_JSON_CHARS) {
                return;
            }
            JsonElement parsed = new JsonParser().parse(json);
            if (!parsed.isJsonObject()) {
                return;
            }
            Random random = entity.worldObj.rand;
            List<EntityItem> generated = new ArrayList<EntityItem>();
            generate(parsed.getAsJsonObject(), event, entity, random, generated, 0,
                    new HashSet<String>());
            // Apply atomically: a malformed table leaves the vanilla drops untouched.
            event.drops.clear();
            event.drops.addAll(generated);
        } catch (Exception error) {
            InfinityWhat.LOGGER.warn("Loot Studio: failed to apply override for " + tableId, error);
        }
    }

    private void generate(JsonObject table, LivingDropsEvent event, Entity entity, Random random,
                          List<EntityItem> out, int depth, Set<String> seen) {
        if (depth > MAX_DEPTH || out.size() >= MAX_ITEMS) {
            return;
        }
        if (!table.has("pools") || !table.get("pools").isJsonArray()) {
            return;
        }
        for (JsonElement poolElement : table.getAsJsonArray("pools")) {
            if (out.size() >= MAX_ITEMS) {
                return;
            }
            if (!poolElement.isJsonObject()) {
                continue;
            }
            JsonObject pool = poolElement.getAsJsonObject();
            if (!conditionsPass(pool, event, random)) {
                continue;
            }
            int rolls = rolls(pool, random);
            JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                    ? pool.getAsJsonArray("entries") : new JsonArray();
            for (int roll = 0; roll < rolls && out.size() < MAX_ITEMS; roll++) {
                JsonObject entry = pickWeighted(entries, random);
                if (entry != null) {
                    applyEntry(entry, event, entity, random, out, depth, seen);
                }
            }
        }
    }

    private void applyEntry(JsonObject entry, LivingDropsEvent event, Entity entity, Random random,
                            List<EntityItem> out, int depth, Set<String> seen) {
        if (out.size() >= MAX_ITEMS) {
            return;
        }
        String type = type(entry, "type", "item");
        if (!conditionsPass(entry, event, random)) {
            return;
        }
        if ("item".equals(type)) {
            addItem(entry, event, entity, random, out);
        } else if ("empty".equals(type)) {
            // Occupies a weighted slot without producing anything.
        } else if ("loot_table".equals(type)) {
            applyReferencedTable(entry, event, entity, random, out, depth, seen);
        } else if ("alternatives".equals(type)) {
            for (JsonElement childElement : children(entry)) {
                if (!childElement.isJsonObject()) {
                    continue;
                }
                JsonObject child = childElement.getAsJsonObject();
                if (conditionsPass(child, event, random)) {
                    applyEntry(child, event, entity, random, out, depth + 1, seen);
                    return;
                }
            }
        } else if ("group".equals(type) || "sequence".equals(type)) {
            for (JsonElement childElement : children(entry)) {
                if (childElement.isJsonObject()) {
                    applyEntry(childElement.getAsJsonObject(), event, entity, random, out,
                            depth + 1, seen);
                }
            }
        }
    }

    private void addItem(JsonObject entry, LivingDropsEvent event, Entity entity, Random random,
                         List<EntityItem> out) {
        if (!entry.has("name")) {
            return;
        }
        Item item = Item.getByNameOrId(entry.get("name").getAsString());
        if (item == null) {
            return;
        }
        int count = 1;
        int meta = 0;
        if (entry.has("functions") && entry.get("functions").isJsonArray()) {
            for (JsonElement functionElement : entry.getAsJsonArray("functions")) {
                if (!functionElement.isJsonObject()) {
                    continue;
                }
                JsonObject function = functionElement.getAsJsonObject();
                if (!conditionsPass(function, event, random)) {
                    continue;
                }
                String functionName = type(function, "function", "");
                if ("set_count".equals(functionName)) {
                    count = countOf(function, random, count);
                } else if ("set_data".equals(functionName) && function.has("data")
                        && function.get("data").isJsonPrimitive()) {
                    try {
                        meta = function.get("data").getAsInt();
                    } catch (RuntimeException ignored) {
                        // Leave the default metadata.
                    }
                } else if ("looting_enchant".equals(functionName)) {
                    count += random.nextInt(Math.max(0, event.lootingLevel) * 2 + 1);
                }
            }
        }
        if (count <= 0) {
            return;
        }
        ItemStack stack = new ItemStack(item, Math.min(count, 64), Math.max(0, meta));
        stack.stackSize = Math.min(stack.stackSize, stack.getMaxStackSize());
        World world = entity.worldObj;
        EntityItem drop = new EntityItem(world, entity.posX, entity.posY, entity.posZ, stack);
        drop.motionX = (random.nextDouble() - 0.5D) * 0.2D;
        drop.motionY = random.nextDouble() * 0.2D;
        drop.motionZ = (random.nextDouble() - 0.5D) * 0.2D;
        out.add(drop);
    }

    private void applyReferencedTable(JsonObject entry, LivingDropsEvent event, Entity entity,
                                      Random random, List<EntityItem> out, int depth,
                                      Set<String> seen) {
        if (depth >= MAX_DEPTH || !entry.has("name")) {
            return;
        }
        String name = entry.get("name").getAsString();
        if (!seen.add(name)) {
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        try {
            Path file = LootStudioService.overrideFile(server, new ResourceLocation(name));
            if (!Files.isRegularFile(file)) {
                // Only overrides are resolvable on 1.8 (there are no built-in tables).
                return;
            }
            String json = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (json.length() > LootStudioService.MAX_JSON_CHARS) {
                return;
            }
            JsonElement parsed = new JsonParser().parse(json);
            if (parsed.isJsonObject()) {
                generate(parsed.getAsJsonObject(), event, entity, random, out, depth + 1, seen);
            }
        } catch (Exception ignored) {
            // A broken referenced table only skips that reference.
        }
    }

    private int rolls(JsonObject pool, Random random) {
        if (!pool.has("rolls")) {
            return 1;
        }
        JsonElement rolls = pool.get("rolls");
        int value;
        if (rolls.isJsonPrimitive()) {
            try {
                value = rolls.getAsInt();
            } catch (RuntimeException error) {
                value = 1;
            }
        } else if (rolls.isJsonObject()) {
            JsonObject range = rolls.getAsJsonObject();
            int min = intValue(range, "min", 1);
            int max = intValue(range, "max", min);
            if (max < min) {
                int swap = min;
                min = max;
                max = swap;
            }
            value = max <= min ? min : min + random.nextInt(max - min + 1);
        } else {
            value = 1;
        }
        return Math.max(0, Math.min(MAX_ROLLS, value));
    }

    private int countOf(JsonObject function, Random random, int fallback) {
        if (!function.has("count")) {
            return fallback;
        }
        JsonElement count = function.get("count");
        if (count.isJsonPrimitive()) {
            try {
                return count.getAsInt();
            } catch (RuntimeException error) {
                return fallback;
            }
        }
        if (count.isJsonObject()) {
            JsonObject range = count.getAsJsonObject();
            int min = intValue(range, "min", 1);
            int max = intValue(range, "max", min);
            if (max < min) {
                int swap = min;
                min = max;
                max = swap;
            }
            min = Math.max(0, Math.min(64, min));
            max = Math.max(0, Math.min(64, max));
            return max <= min ? min : min + random.nextInt(max - min + 1);
        }
        return fallback;
    }

    private JsonObject pickWeighted(JsonArray entries, Random random) {
        int total = 0;
        for (JsonElement element : entries) {
            if (!element.isJsonObject()) {
                continue;
            }
            int weight = intValue(element.getAsJsonObject(), "weight", 1);
            if (weight > 0) {
                total += Math.min(weight, MAX_WEIGHT);
            }
        }
        if (total <= 0) {
            return null;
        }
        int pick = random.nextInt(total);
        for (JsonElement element : entries) {
            if (!element.isJsonObject()) {
                continue;
            }
            int weight = Math.max(0, Math.min(
                    intValue(element.getAsJsonObject(), "weight", 1), MAX_WEIGHT));
            pick -= weight;
            if (pick < 0) {
                return element.getAsJsonObject();
            }
        }
        return null;
    }

    private boolean conditionsPass(JsonObject holder, LivingDropsEvent event, Random random) {
        if (!holder.has("conditions") || !holder.get("conditions").isJsonArray()) {
            return true;
        }
        for (JsonElement conditionElement : holder.getAsJsonArray("conditions")) {
            if (!conditionElement.isJsonObject()) {
                continue;
            }
            JsonObject condition = conditionElement.getAsJsonObject();
            String name = type(condition, "condition", "");
            if ("random_chance".equals(name)) {
                if (random.nextFloat() >= floatValue(condition, "chance", 0F)) {
                    return false;
                }
            } else if ("random_chance_with_looting".equals(name)) {
                float chance = floatValue(condition, "chance", 0F)
                        + event.lootingLevel * floatValue(condition, "looting_multiplier", 0F);
                if (random.nextFloat() >= chance) {
                    return false;
                }
            } else if ("killed_by_player".equals(name)) {
                if (event.source == null
                        || !(event.source.getEntity() instanceof EntityPlayer)) {
                    return false;
                }
            } else if ("inverted".equals(name) && condition.has("term")
                    && condition.get("term").isJsonObject()) {
                JsonObject wrapper = new JsonObject();
                JsonArray array = new JsonArray();
                array.add(condition.get("term"));
                wrapper.add("conditions", array);
                if (conditionsPass(wrapper, event, random)) {
                    return false;
                }
            }
            // Unknown conditions are treated as satisfied on 1.8.
        }
        return true;
    }

    private static JsonArray children(JsonObject entry) {
        return entry.has("children") && entry.get("children").isJsonArray()
                ? entry.getAsJsonArray("children") : new JsonArray();
    }

    private static String type(JsonObject object, String key, String fallback) {
        if (object == null || !object.has(key)) {
            return fallback;
        }
        String value = object.get(key).getAsString();
        return value.startsWith("minecraft:") ? value.substring(10) : value;
    }

    private static int intValue(JsonObject object, String key, int fallback) {
        if (object == null || !object.has(key)) {
            return fallback;
        }
        try {
            return object.get(key).getAsInt();
        } catch (RuntimeException error) {
            return fallback;
        }
    }

    private static float floatValue(JsonObject object, String key, float fallback) {
        if (object == null || !object.has(key)) {
            return fallback;
        }
        try {
            return object.get(key).getAsFloat();
        } catch (RuntimeException error) {
            return fallback;
        }
    }
}
