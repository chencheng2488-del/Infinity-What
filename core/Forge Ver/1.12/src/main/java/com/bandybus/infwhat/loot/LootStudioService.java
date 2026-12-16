package com.bandybus.infwhat.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraft.world.storage.loot.LootTableList;
import net.minecraft.world.storage.loot.LootTableManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * Loot Studio for 1.12: JSON export/import and per-world loot table override generation.
 *
 * <p>1.12 has no datapacks. {@code LootTableManager} loads per-world tables from
 * {@code <world>/data/loot_tables/<namespace>/<path>.json} (see the base folder passed by
 * {@code WorldServer}), which is exactly where overrides are written here. Vanilla/mod built-in
 * tables are read from the classpath, {@code /assets/<namespace>/loot_tables/<path>.json}.</p>
 */
public final class LootStudioService {

    /** Kept for parity with the modern API; no datapack is generated on 1.12. */
    public static final String DATAPACK_ID = "file/infwhat_loot_studio";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_JSON_LENGTH = 1048576;
    private static final Method GET_LOOT_TABLE = findGetLootTable();

    private LootStudioService() {
    }

    private static Method findGetLootTable() {
        try {
            Method method = EntityLiving.class.getDeclaredMethod("getLootTable");
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException | RuntimeException error) {
            return null;
        }
    }

    /**
     * Resolves the default loot table of a registered entity. 1.12 has no EntityType and the
     * registry id does not always match the table name (mooshroom uses entities/mushroom_cow),
     * so the protected {@code EntityLiving.getLootTable()} is invoked on a fresh instance.
     */
    public static ResourceLocation defaultLootTable(ResourceLocation entityId, World world) {
        if (entityId == null) {
            return null;
        }
        // 1.12's EntityLiving#getLootTable is protected and differs between
        // mappings/Forge builds. Keep the reflection fast path, but never let a
        // failed lookup hide every mob from the studio.
        ResourceLocation fallback = new ResourceLocation(entityId.getNamespace(),
                "entities/" + entityId.getPath());
        if (GET_LOOT_TABLE == null) {
            return fallback;
        }
        Class<? extends Entity> clazz = EntityList.getClass(entityId);
        if (clazz == null) {
            return fallback;
        }
        Entity entity;
        try {
            entity = EntityList.newEntity(clazz, world);
        } catch (RuntimeException error) {
            return fallback;
        }
        if (!(entity instanceof EntityLiving)) {
            return fallback;
        }
        try {
            Object result = GET_LOOT_TABLE.invoke(entity);
            if (result instanceof ResourceLocation) {
                ResourceLocation table = (ResourceLocation) result;
                if (LootTableList.EMPTY.equals(table)) {
                    return fallback;
                }
                return table;
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Some entity states (e.g. a zombie's villager flag) cannot be resolved headlessly.
        }
        return fallback;
    }

    public static List<ResourceLocation> listEntities(World world) {
        List<ResourceLocation> result = new ArrayList<ResourceLocation>();
        for (ResourceLocation id : EntityList.getEntityNameList()) {
            Class<? extends Entity> clazz = EntityList.getClass(id);
            if (clazz != null && EntityLiving.class.isAssignableFrom(clazz)) {
                result.add(id);
            }
        }
        Collections.sort(result, new Comparator<ResourceLocation>() {
            @Override
            public int compare(ResourceLocation left, ResourceLocation right) {
                return left.toString().compareTo(right.toString());
            }
        });
        return result;
    }

    public static Path exportDirectory(MinecraftServer server) {
        return server.getDataDirectory().toPath().resolve("config").resolve("infwhat-loot-studio");
    }

    private static Path worldDirectory(MinecraftServer server) {
        WorldServer overworld = server.getWorld(0);
        if (overworld == null) {
            throw new IllegalStateException("overworld is not loaded");
        }
        return overworld.getSaveHandler().getWorldDirectory().toPath();
    }

    private static Path dataRoot(MinecraftServer server) {
        return worldDirectory(server).resolve("data").resolve("loot_tables").normalize();
    }

    public static Path overrideFile(MinecraftServer server, ResourceLocation tableId) {
        return dataRoot(server).resolve(tableId.getNamespace())
                .resolve(tableId.getPath() + ".json").normalize();
    }

    public static String readSourceJson(MinecraftServer server, ResourceLocation tableId) throws IOException {
        String resource = "/assets/" + tableId.getNamespace() + "/loot_tables/"
                + tableId.getPath() + ".json";
        InputStream in = LootTableManager.class.getResourceAsStream(resource);
        if (in == null) {
            return emptyTableJson();
        }
        try {
            return readAll(in);
        } finally {
            in.close();
        }
    }

    public static void export(MinecraftServer server, ResourceLocation tableId, String name) throws IOException {
        String json = readSourceJson(server, tableId);
        JsonElement parsed = new JsonParser().parse(json);
        Path dir = exportDirectory(server);
        Files.createDirectories(dir);
        Path file = dir.resolve(safeName(name));
        writeString(file, GSON.toJson(parsed));
    }

    public static void importJson(MinecraftServer server, ResourceLocation tableId, String name) throws IOException {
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

    public static void setSimpleDrop(MinecraftServer server, ResourceLocation tableId, ResourceLocation item,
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

    public static void clear(MinecraftServer server, ResourceLocation tableId) throws IOException {
        writeOverride(server, tableId, emptyTableJson());
    }

    public static void writeJsonOverride(MinecraftServer server, ResourceLocation tableId, String json)
            throws IOException {
        if (json == null || json.length() > MAX_JSON_LENGTH) {
            throw new IOException("JSON too large");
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

    public static String readTableJson(MinecraftServer server, ResourceLocation tableId) throws IOException {
        Path root = dataRoot(server);
        Path override = overrideFile(server, tableId);
        if (!override.startsWith(root)) {
            throw new IOException("refusing to read outside the loot_tables directory");
        }
        if (Files.isRegularFile(override)) {
            return readString(override);
        }
        return readSourceJson(server, tableId);
    }

    public static void addSimpleEntry(MinecraftServer server, ResourceLocation tableId,
                                      ResourceLocation item, int weight, int min, int max) throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        entries.add(itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void updateSimpleEntry(MinecraftServer server, ResourceLocation tableId, int index,
                                         ResourceLocation item, int weight, int min, int max) throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        if (index < 0 || index >= entries.size()) {
            throw new IOException("drop index out of range: " + index);
        }
        JsonObject existing = entries.get(index).getAsJsonObject();
        if (!existing.has("type") || !isItemEntryType(existing.get("type").getAsString())) {
            throw new IOException("only simple item entries can be edited in the GUI");
        }
        entries.set(index, itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void removeEntry(MinecraftServer server, ResourceLocation tableId, int index) throws IOException {
        JsonObject root = parseRoot(readTableJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        if (index < 0 || index >= entries.size()) {
            throw new IOException("drop index out of range: " + index);
        }
        entries.remove(index);
        writeOverride(server, tableId, GSON.toJson(root));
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
        if (!pool.has("entries") || !pool.get("entries").isJsonArray()) {
            pool.add("entries", new JsonArray());
        }
        return pool.getAsJsonArray("entries");
    }

    /**
     * 1.12's LootEntry serializer only knows the bare type names {@code item}, {@code loot_table}
     * and {@code empty}; a namespaced {@code minecraft:item} would make the whole table fail to
     * load. Function names are resolved as ResourceLocations, so {@code set_count} is canonical.
     */
    private static boolean isItemEntryType(String type) {
        return "item".equals(type) || "minecraft:item".equals(type);
    }

    private static JsonObject itemEntry(ResourceLocation item, int weight, int min, int max) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "item");
        entry.addProperty("name", item.toString());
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

    public static boolean reset(MinecraftServer server, ResourceLocation tableId) throws IOException {
        Path root = dataRoot(server);
        Path file = overrideFile(server, tableId);
        if (!file.startsWith(root)) {
            throw new IOException("refusing to delete outside the loot_tables directory");
        }
        boolean removed = Files.deleteIfExists(file);
        reload(server);
        return removed;
    }

    /**
     * Reloads the server's loot tables after an override changed. 1.12's {@code /reload} logic
     * lives in {@code MinecraftServer.reload()}; it also reloads advancements/functions, which is
     * harmless and keeps the override effective immediately.
     */
    public static void reload(final MinecraftServer server) throws IOException {
        if (server == null) {
            return;
        }
        if (server.isCallingFromMinecraftThread()) {
            server.reload();
        } else {
            server.addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    server.reload();
                }
            });
        }
    }

    private static void writeOverride(MinecraftServer server, ResourceLocation tableId, String json)
            throws IOException {
        Path root = dataRoot(server);
        Path file = overrideFile(server, tableId);
        if (!file.startsWith(root)) {
            throw new IOException("refusing to write outside the loot_tables directory");
        }
        Files.createDirectories(file.getParent());
        writeString(file, json);
        reload(server);
    }

    private static String readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int read;
        while ((read = in.read(buffer)) != -1) {
            out.write(buffer, 0, read);
        }
        return new String(out.toByteArray(), StandardCharsets.UTF_8);
    }

    private static String readString(Path file) throws IOException {
        return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
    }

    private static void writeString(Path file, String value) throws IOException {
        Files.write(file, value.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static String emptyTableJson() {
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
}
