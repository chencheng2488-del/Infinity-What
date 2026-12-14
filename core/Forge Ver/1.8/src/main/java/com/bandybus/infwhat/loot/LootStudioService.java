package com.bandybus.infwhat.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Loot Studio data layer for the old Forge releases.
 *
 * <p>There are no datapacks before 1.13, so a table override is simply the world's
 * {@code data/loot_tables/<namespace>/<path>.json}; the world's {@code LootTableManager}
 * resolves that directory before its built-in classpath tables. Writing the file and
 * calling {@code reloadLootTables()} therefore has the same effect as a datapack on the
 * modern release. 1.8.x has no vanilla loot-table system at all: the same files are
 * consumed by {@link LootStudioDropEngine} instead.</p>
 */
public final class LootStudioService {

    /** Upper bound accepted for a loot-table JSON document (the 2.3.6 limit). */
    public static final int MAX_JSON_CHARS = 30720;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private LootStudioService() {
    }

    public static List<String> listEntities() {
        List<String> result = new ArrayList<String>();
        for (String name : LootStudioCompat.livingEntityNames()) {
            ResourceLocation table = LootStudioCompat.defaultLootTable(name);
            if (table != null && !"minecraft:empty".equals(table.toString())) {
                result.add(name);
            }
        }
        Collections.sort(result);
        return result;
    }

    public static ResourceLocation defaultLootTable(String entityName) {
        if (entityName == null) {
            return null;
        }
        return LootStudioCompat.defaultLootTable(entityName);
    }

    /** Registry name of the given entity (1.8-1.10 style or ResourceLocation style). */
    public static String entityId(net.minecraft.entity.Entity entity) {
        return LootStudioCompat.entityId(entity);
    }

    public static net.minecraft.entity.Entity createEntity(String entityName,
                                                          net.minecraft.world.World world) {
        return LootStudioCompat.createEntity(entityName, world);
    }

    /** Supplies the client world for entity previews without loading client classes on a server. */
    public interface WorldSource {
        net.minecraft.world.World get();
    }

    private static volatile WorldSource clientWorldSource;

    public static void setClientWorldSource(WorldSource source) {
        clientWorldSource = source;
    }

    /** Client world when available (previews), otherwise the server overworld. */
    public static net.minecraft.world.World currentWorld() {
        WorldSource source = clientWorldSource;
        if (source != null) {
            net.minecraft.world.World world = source.get();
            if (world != null) {
                return world;
            }
        }
        return LootStudioCompat.currentWorld();
    }

    /** Localised display name for the entity list; falls back to the registry name. */
    public static String entityDisplayName(String entityName) {
        net.minecraft.entity.Entity entity = LootStudioCompat.createEntity(entityName,
                currentWorld());
        if (entity == null) {
            return entityName;
        }
        String name = entity.getCommandSenderName();
        return name == null || name.isEmpty() ? entityName : name;
    }

    public static Path exportDirectory(MinecraftServer server) {
        return server.getDataDirectory().toPath().resolve("config").resolve("infwhat-loot-studio");
    }

    private static Path dataDirectory(MinecraftServer server) throws IOException {
        WorldServer world = DimensionManager.getWorld(0);
        if (world == null || world.getSaveHandler() == null
                || world.getSaveHandler().getWorldDirectory() == null) {
            throw new IOException("world data directory is not available");
        }
        return world.getSaveHandler().getWorldDirectory().toPath()
                .resolve("data").resolve("loot_tables");
    }

    public static String readSourceJson(MinecraftServer server, ResourceLocation tableId)
            throws IOException {
        String json = LootStudioCompat.readSourceJson(tableId);
        return json == null ? emptyTableJson() : json;
    }

    public static void export(MinecraftServer server, ResourceLocation tableId, String name)
            throws IOException {
        String json = readSourceJson(server, tableId);
        JsonElement parsed = new JsonParser().parse(json);
        Path dir = exportDirectory(server);
        Files.createDirectories(dir);
        Path file = dir.resolve(safeName(name));
        writeString(file, GSON.toJson(parsed),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public static void importJson(MinecraftServer server, ResourceLocation tableId, String name)
            throws IOException {
        Path file = exportDirectory(server).resolve(safeName(name));
        if (!Files.isRegularFile(file)) {
            throw new IOException("export file not found: " + file.getFileName());
        }
        String json = readString(file);
        if (json.length() > MAX_JSON_CHARS) {
            throw new IOException("JSON too large (limit " + MAX_JSON_CHARS + " characters)");
        }
        JsonElement parsed = new JsonParser().parse(json);
        if (!parsed.isJsonObject() || !parsed.getAsJsonObject().has("pools")
                || !parsed.getAsJsonObject().get("pools").isJsonArray()) {
            throw new IOException("not a loot table: top-level pools[] is required");
        }
        writeOverride(server, tableId, GSON.toJson(parsed));
    }

    public static void setSimpleDrop(MinecraftServer server, ResourceLocation tableId,
                                     String item, int weight, int min, int max) throws IOException {
        validateCounts(weight, min, max);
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

    public static void clear(MinecraftServer server, ResourceLocation tableId) throws IOException {
        writeOverride(server, tableId, emptyTableJson());
    }

    public static void writeJsonOverride(MinecraftServer server, ResourceLocation tableId, String json)
            throws IOException {
        if (json == null || json.length() > MAX_JSON_CHARS) {
            throw new IOException("JSON too large (limit " + MAX_JSON_CHARS + " characters)");
        }
        JsonElement parsed;
        try {
            parsed = new JsonParser().parse(json);
        } catch (RuntimeException error) {
            throw new IOException("invalid JSON: " + error.getMessage());
        }
        if (!parsed.isJsonObject()) {
            throw new IOException("loot table must be a JSON object");
        }
        if (!parsed.getAsJsonObject().has("pools")) {
            parsed.getAsJsonObject().add("pools", new JsonArray());
        }
        writeOverride(server, tableId, GSON.toJson(parsed));
    }

    public static String readTableJson(MinecraftServer server, ResourceLocation tableId)
            throws IOException {
        Path override = overrideFile(server, tableId);
        if (Files.isRegularFile(override)) {
            return readString(override);
        }
        return readSourceJson(server, tableId);
    }

    public static void addSimpleEntry(MinecraftServer server, ResourceLocation tableId,
                                      String item, int weight, int min, int max) throws IOException {
        validateCounts(weight, min, max);
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonObject pool = firstPool(root);
        pool.getAsJsonArray("entries").add(itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void updateSimpleEntry(MinecraftServer server, ResourceLocation tableId, int index,
                                         String item, int weight, int min, int max) throws IOException {
        validateCounts(weight, min, max);
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonObject pool = firstPool(root);
        JsonArray entries = pool.getAsJsonArray("entries");
        if (index < 0 || index >= entries.size()) {
            throw new IOException("drop index out of range: " + index);
        }
        if (!entries.get(index).isJsonObject()) {
            throw new IOException("only simple item entries can be edited in the GUI");
        }
        JsonObject existing = entries.get(index).getAsJsonObject();
        String type = existing.has("type") ? existing.get("type").getAsString() : "";
        if (!"item".equals(type) && !"minecraft:item".equals(type)) {
            throw new IOException("only simple item entries can be edited in the GUI");
        }
        // Gson 2.x JsonArray has no set(int, ...); rebuild the array instead.
        JsonArray updated = new JsonArray();
        for (int i = 0; i < entries.size(); i++) {
            updated.add(i == index ? itemEntry(item, weight, min, max) : entries.get(i));
        }
        pool.add("entries", updated);
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void removeEntry(MinecraftServer server, ResourceLocation tableId, int index)
            throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonObject pool = firstPool(root);
        JsonArray entries = pool.getAsJsonArray("entries");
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

    /** Deletes the override and reloads; true if an override existed. */
    public static boolean reset(MinecraftServer server, ResourceLocation tableId) throws IOException {
        Path file = overrideFile(server, tableId);
        boolean removed = Files.deleteIfExists(file);
        reload(server);
        return removed;
    }

    public static void reload(MinecraftServer server) throws IOException {
        LootStudioCompat.reloadLootTables();
    }

    public static Path overrideFile(MinecraftServer server, ResourceLocation tableId)
            throws IOException {
        Path data = dataDirectory(server);
        Path file = data.resolve(tableId.getResourceDomain())
                .resolve(tableId.getResourcePath() + ".json").normalize();
        if (!file.startsWith(data.normalize())) {
            throw new IOException("invalid loot table path");
        }
        return file;
    }

    private static void writeOverride(MinecraftServer server, ResourceLocation tableId, String json)
            throws IOException {
        Path file = overrideFile(server, tableId);
        Files.createDirectories(file.getParent());
        writeString(file, json, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        reload(server);
    }

    private static void validateCounts(int weight, int min, int max) throws IOException {
        if (weight < 1 || weight > 1000) {
            throw new IOException("weight must be between 1 and 1000");
        }
        if (min < 1 || min > 64 || max < 1 || max > 64) {
            throw new IOException("count must be between 1 and 64");
        }
        if (min > max) {
            throw new IOException("min must be <= max");
        }
    }

    private static JsonObject parseRoot(String json) throws IOException {
        JsonElement parsed;
        try {
            parsed = new JsonParser().parse(json);
        } catch (RuntimeException error) {
            throw new IOException("invalid JSON: " + error.getMessage());
        }
        if (!parsed.isJsonObject()) {
            throw new IOException("loot table is not a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();
        if (!root.has("pools") || !root.get("pools").isJsonArray()) {
            root.add("pools", new JsonArray());
        }
        return root;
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
            JsonElement first = pools.get(0);
            if (first.isJsonObject()) {
                pool = first.getAsJsonObject();
            } else {
                // Gson 2.x JsonArray has no set(int, ...); rebuild the pool list instead.
                pool = new JsonObject();
                pool.addProperty("rolls", 1.0);
                pool.add("entries", new JsonArray());
                JsonArray rebuilt = new JsonArray();
                rebuilt.add(pool);
                for (int i = 1; i < pools.size(); i++) {
                    rebuilt.add(pools.get(i));
                }
                root.add("pools", rebuilt);
            }
        }
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) {
            pool.add("entries", new JsonArray());
        }
        return pool;
    }

    private static JsonObject itemEntry(String item, int weight, int min, int max) {
        JsonObject entry = new JsonObject();
        // 1.9-1.12 loot tables use unprefixed entry/function ids.
        entry.addProperty("type", "item");
        entry.addProperty("name", item);
        entry.addProperty("weight", weight);
        JsonObject count = new JsonObject();
        count.addProperty("min", min);
        count.addProperty("max", max);
        JsonObject function = new JsonObject();
        function.addProperty("function", "set_count");
        function.add("count", count);
        JsonArray functions = new JsonArray();
        functions.add(function);
        entry.add("functions", functions);
        return entry;
    }

    private static String emptyTableJson() {
        return "{\"type\":\"minecraft:entity\",\"pools\":[]}";
    }

    public static String safeName(String name) throws IOException {
        if (name == null || !name.matches("[A-Za-z0-9._-]+") || name.length() > 64
                || name.indexOf("..") >= 0 || ".".equals(name)) {
            throw new IOException(
                    "invalid file name; use A-Z, a-z, 0-9, dot, underscore or dash (max 64)");
        }
        if (!name.endsWith(".json")) {
            name = name + ".json";
        }
        return name;
    }

    private static String readAll(InputStream in) throws IOException {
        java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String readString(Path file) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return readAll(in);
        }
    }

    private static void writeString(Path file, String value, StandardOpenOption... options)
            throws IOException {
        Files.write(file, value.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }
}
