package com.bandybus.infwhat.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Phase 1 Loot Studio for 1.7.10.
 *
 * <p>1.7.10 has no JSON loot tables and no datapacks, so the modern "read the vanilla table /
 * write a datapack override" service is adapted as follows:</p>
 * <ul>
 *   <li>the source table is an empty template ({@code {"type":"minecraft:entity","pools":[]}});</li>
 *   <li>edits are written to {@code <server>/config/infwhat-loot-studio/tables/<entity>.json};</li>
 *   <li>{@link LootStudioDrops} reads that override at drop time and replaces the entity's
 *       drops through Forge's {@code LivingDropsEvent};</li>
 *   <li>exports go to {@code <server>/config/infwhat-loot-studio/<name>.json}, exactly like the
 *       modern release.</li>
 * </ul>
 * <p>The JSON shape (pools / entries / weight / set_count) matches the modern Loot Studio
 * format, so exported files stay interchangeable.</p>
 */
public final class LootStudioService {

    private static final String DATAPACK_NAME = "infwhat_loot_studio";
    private static final Charset UTF_8 = Charset.forName("UTF-8");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Object LOCK = new Object();

    private LootStudioService() {
    }

    /** Canonical table id for an entity argument, or null when the entity is unknown. */
    public static String defaultLootTable(String entityId) {
        return LootEntityRegistry.defaultLootTable(entityId);
    }

    /** All living entities that can own a table, sorted. */
    public static List<String> listEntities() {
        return LootEntityRegistry.listIds();
    }

    public static Path exportDirectory(MinecraftServer server) {
        return server.getFile("config").toPath().resolve("infwhat-loot-studio");
    }

    /** Old-version replacement for the world datapack: plain per-entity override files. */
    public static Path overrideDirectory(MinecraftServer server) {
        return exportDirectory(server).resolve("tables");
    }

    public static Path overrideFile(MinecraftServer server, String tableId) {
        return overrideDirectory(server).resolve(sanitizeTableId(tableId) + ".json").normalize();
    }

    /** True when an override exists for the entity (used by the drop runtime). */
    public static boolean hasOverride(MinecraftServer server, String tableId) {
        return server != null && tableId != null
                && Files.isRegularFile(overrideFile(server, tableId));
    }

    /** 1.7.10 has no vanilla JSON table; the source is always an empty template. */
    public static String readSourceJson(MinecraftServer server, String tableId) throws IOException {
        return emptyTableJson();
    }

    public static void export(MinecraftServer server, String tableId, String name) throws IOException {
        // Old versions have no vanilla JSON source, so "export" backs up the effective table
        // (the override when one exists, otherwise the empty template).
        String json = readTableJson(server, tableId);
        JsonElement parsed = new JsonParser().parse(json);
        Path dir = exportDirectory(server);
        Files.createDirectories(dir);
        Path file = dir.resolve(safeName(name));
        writeString(file, GSON.toJson(parsed));
    }

    public static void importJson(MinecraftServer server, String tableId, String name)
            throws IOException {
        Path file = exportDirectory(server).resolve(safeName(name));
        if (!Files.isRegularFile(file)) {
            throw new IOException("export file not found: " + file.getFileName());
        }
        String json = readString(file);
        JsonElement parsed = new JsonParser().parse(json);
        if (!parsed.isJsonObject() || !parsed.getAsJsonObject().has("pools")
                || !parsed.getAsJsonObject().get("pools").isJsonArray()) {
            throw new IOException("not a loot table: top-level pools[] is required");
        }
        writeOverride(server, tableId, GSON.toJson(parsed));
    }

    public static void setSimpleDrop(MinecraftServer server, String tableId, String item,
                                     int weight, int min, int max) throws IOException {
        JsonObject root = new JsonObject();
        root.addProperty("type", "minecraft:entity");
        JsonObject pool = new JsonObject();
        pool.addProperty("rolls", 1.0);
        JsonArray entries = new JsonArray();
        entries.add(itemEntry(item, weight, min, max));
        pool.add("entries", entries);
        JsonArray pools = new JsonArray();
        pools.add(pool);
        root.add("pools", pools);
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void clear(MinecraftServer server, String tableId) throws IOException {
        writeOverride(server, tableId, emptyTableJson());
    }

    public static void writeJsonOverride(MinecraftServer server, String tableId, String json)
            throws IOException {
        if (json == null || json.getBytes(UTF_8).length > 30000) {
            throw new IOException("JSON too large; max ~30 KB");
        }
        JsonElement parsed = new JsonParser().parse(json);
        if (!parsed.isJsonObject()) {
            throw new IOException("loot table must be a JSON object");
        }
        if (!parsed.getAsJsonObject().has("pools")) {
            parsed.getAsJsonObject().add("pools", new JsonArray());
        }
        writeOverride(server, tableId, GSON.toJson(parsed));
    }

    public static String readTableJson(MinecraftServer server, String tableId) throws IOException {
        Path override = overrideFile(server, tableId);
        if (Files.isRegularFile(override)) {
            return readString(override);
        }
        return readSourceJson(server, tableId);
    }

    public static void addSimpleEntry(MinecraftServer server, String tableId, String item,
                                      int weight, int min, int max) throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        entries.add(itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void updateSimpleEntry(MinecraftServer server, String tableId, int index,
                                         String item, int weight, int min, int max)
            throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonObject pool = firstPool(root);
        JsonArray entries = poolEntries(pool);
        if (index < 0 || index >= entries.size()) {
            throw new IOException("drop index out of range: " + index);
        }
        JsonObject existing = entries.get(index).getAsJsonObject();
        if (!existing.has("type") || !"minecraft:item".equals(existing.get("type").getAsString())) {
            throw new IOException("only simple minecraft:item entries can be edited in the GUI");
        }
        // Gson 2.2 (Minecraft 1.7.10) has no JsonArray.set; rebuild the array instead.
        JsonArray updated = new JsonArray();
        for (int i = 0; i < entries.size(); i++) {
            updated.add(i == index ? itemEntry(item, weight, min, max) : entries.get(i));
        }
        pool.add("entries", updated);
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void removeEntry(MinecraftServer server, String tableId, int index)
            throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonObject pool = firstPool(root);
        JsonArray entries = poolEntries(pool);
        if (index < 0 || index >= entries.size()) {
            throw new IOException("drop index out of range: " + index);
        }
        JsonArray updated = new JsonArray();
        for (int i = 0; i < entries.size(); i++) {
            if (i != index) {
                updated.add(entries.get(i));
            }
        }
        pool.add("entries", updated);
        writeOverride(server, tableId, GSON.toJson(root));
    }

    /** Deletes the override so the entity falls back to its vanilla drops. */
    public static boolean reset(MinecraftServer server, String tableId) throws IOException {
        Path file = overrideFile(server, tableId);
        synchronized (LOCK) {
            return Files.deleteIfExists(file);
        }
    }

    /**
     * 1.7.10 reads override files at drop time, so there is no datapack to reload. The method is
     * kept for command/packet parity with modern releases.
     */
    public static void reload(MinecraftServer server) throws IOException {
        // No-op: overrides are applied live by LivingDropsEvent.
    }

    private static JsonObject parseRoot(String json) throws IOException {
        JsonElement parsed = new JsonParser().parse(json);
        if (!parsed.isJsonObject()) {
            throw new IOException("loot table is not a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();
        if (!root.has("pools") || !root.get("pools").isJsonArray()) {
            root.add("pools", new JsonArray());
        }
        return root;
    }

    private static JsonArray firstPoolEntries(JsonObject root) {
        JsonObject pool = firstPool(root);
        return poolEntries(pool);
    }

    private static JsonObject firstPool(JsonObject root) {
        if (!root.has("pools") || !root.get("pools").isJsonArray()) {
            root.add("pools", new JsonArray());
        }
        JsonArray pools = root.getAsJsonArray("pools");
        JsonObject pool;
        if (pools.size() == 0) {
            pool = new JsonObject();
            pool.addProperty("rolls", 1.0);
            pool.add("entries", new JsonArray());
            pools.add(pool);
        } else {
            pool = pools.get(0).getAsJsonObject();
        }
        return pool;
    }

    private static JsonArray poolEntries(JsonObject pool) {
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) {
            pool.add("entries", new JsonArray());
        }
        return pool.getAsJsonArray("entries");
    }

    private static JsonObject itemEntry(String item, int weight, int min, int max) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", item);
        entry.addProperty("weight", weight);
        JsonObject count = new JsonObject();
        count.addProperty("min", min);
        count.addProperty("max", max);
        JsonObject function = new JsonObject();
        function.addProperty("function", "minecraft:set_count");
        function.add("count", count);
        JsonArray functions = new JsonArray();
        functions.add(function);
        entry.add("functions", functions);
        return entry;
    }

    private static void writeOverride(MinecraftServer server, String tableId, String json)
            throws IOException {
        Path file = overrideFile(server, tableId);
        Path dataRoot = overrideDirectory(server).normalize();
        if (!file.startsWith(dataRoot)) {
            throw new IOException("refusing to write outside the Loot Studio tables directory");
        }
        if (json.getBytes(UTF_8).length > 60000) {
            throw new IOException("loot table JSON is too large; max ~30 KB of input");
        }
        synchronized (LOCK) {
            Files.createDirectories(file.getParent());
            writeString(file, json);
        }
    }

    static String readString(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), UTF_8);
        }
    }

    private static void writeString(Path file, String value) throws IOException {
        Files.write(file, value.getBytes(UTF_8), StandardOpenOption.CREATE,
                StandardOpenOption.TRUNCATE_EXISTING);
    }

    static String emptyTableJson() {
        return "{\"type\":\"minecraft:entity\",\"pools\":[]}";
    }

    public static String safeName(String name) throws IOException {
        if (name == null || !name.matches("[A-Za-z0-9._-]+")) {
            throw new IOException("invalid file name; use A-Z, a-z, 0-9, dot, underscore or dash");
        }
        if (!name.endsWith(".json")) {
            name = name + ".json";
        }
        return name;
    }

    static String sanitizeTableId(String tableId) {
        if (tableId == null || !tableId.matches("[a-z0-9_]+")) {
            throw new IllegalArgumentException("invalid table id: " + tableId);
        }
        return tableId;
    }
}
