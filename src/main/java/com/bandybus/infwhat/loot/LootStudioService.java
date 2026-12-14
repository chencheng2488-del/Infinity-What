package com.bandybus.infwhat.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.repository.PackRepository;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

/** Phase 1 Loot Studio: JSON export/import and world-datapack override generation. */
public final class LootStudioService {

    public static final String DATAPACK_ID = "file/infwhat_loot_studio";
    private static final String DATAPACK_NAME = "infwhat_loot_studio";
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private LootStudioService() {
    }

    public static ResourceLocation defaultLootTable(EntityType<?> type) {
        ResourceLocation table = type.getDefaultLootTable();
        if (table == null || "minecraft:empty".equals(table.toString())) {
            return null;
        }
        return table;
    }

    public static List<EntityType<?>> listEntities() {
        return Registry.ENTITY_TYPE.stream()
                .filter(type -> defaultLootTable(type) != null)
                .sorted(Comparator.comparing(type -> EntityType.getKey(type).toString()))
                .collect(Collectors.toList());
    }

    public static Path exportDirectory(MinecraftServer server) {
        return server.getServerDirectory().toPath()
                .resolve("config")
                .resolve("infwhat-loot-studio");
    }

    public static Path datapackDirectory(MinecraftServer server) {
        return server.getWorldPath(LevelResource.ROOT)
                .resolve("datapacks")
                .resolve(DATAPACK_NAME);
    }

    public static String readSourceJson(MinecraftServer server, ResourceLocation tableId) throws IOException {
        ResourceLocation resourceId = new ResourceLocation(
                tableId.getNamespace(), "loot_tables/" + tableId.getPath() + ".json");
        ResourceManager manager = resourceManager(server);
        if (manager == null) {
            return emptyTableJson();
        }
        Resource resource;
        try {
            resource = manager.getResource(resourceId);
        } catch (IOException missing) {
            return emptyTableJson();
        }
        if (resource == null) {
            return emptyTableJson();
        }
        try (InputStream in = resource.getInputStream()) {
            return readAll(in);
        }
    }

    private static ResourceManager resourceManager(MinecraftServer server) {
        try {
            java.lang.reflect.Field field = MinecraftServer.class.getDeclaredField("resources");
            field.setAccessible(true);
            Object resources = field.get(server);
            if (resources instanceof net.minecraft.server.ServerResources) {
                return ((net.minecraft.server.ServerResources) resources).getResourceManager();
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fall through to the empty table below.
        }
        return null;
    }

    public static void export(MinecraftServer server, ResourceLocation tableId, String name) throws IOException {
        String json = readSourceJson(server, tableId);
        JsonElement parsed = new JsonParser().parse(json);
        Path dir = exportDirectory(server);
        Files.createDirectories(dir);
        Path file = dir.resolve(safeName(name));
        writeString(file, GSON.toJson(parsed), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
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
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", item.toString());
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
        JsonArray entries = new JsonArray();
        entries.add(entry);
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
        if (json == null || json.length() > 1_048_576) {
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
        return readSourceJson(server, tableId);
    }

    public static void addSimpleEntry(MinecraftServer server, ResourceLocation tableId,
                                      ResourceLocation item, int weight, int min, int max) throws IOException {
        JsonObject root = parseRoot(readSourceJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        entries.add(itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void updateSimpleEntry(MinecraftServer server, ResourceLocation tableId, int index,
                                         ResourceLocation item, int weight, int min, int max) throws IOException {
        JsonObject root = parseRoot(readSourceJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        if (index < 0 || index >= entries.size()) {
            throw new IOException("drop index out of range: " + index);
        }
        JsonObject existing = entries.get(index).getAsJsonObject();
        if (!existing.has("type") || !"minecraft:item".equals(existing.get("type").getAsString())) {
            throw new IOException("only simple minecraft:item entries can be edited in the GUI");
        }
        entries.set(index, itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void removeEntry(MinecraftServer server, ResourceLocation tableId, int index) throws IOException {
        JsonObject root = parseRoot(readSourceJson(server, tableId));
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

    private static JsonObject itemEntry(ResourceLocation item, int weight, int min, int max) {
        JsonObject entry = new JsonObject();
        entry.addProperty("type", "minecraft:item");
        entry.addProperty("name", item.toString());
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

    public static boolean reset(MinecraftServer server, ResourceLocation tableId) throws IOException {
        Path file = overrideFile(server, tableId);
        boolean removed = Files.deleteIfExists(file);
        reload(server);
        return removed;
    }

    public static void reload(MinecraftServer server) throws IOException {
        PackRepository repository = server.getPackRepository();
        repository.reload();
        if (!repository.getSelectedIds().contains(DATAPACK_ID)) {
            List<String> selected = new ArrayList<>(repository.getSelectedIds());
            selected.add(DATAPACK_ID);
            repository.setSelected(selected);
        }
        if (!repository.getSelectedIds().contains(DATAPACK_ID)) {
            throw new IOException("could not select datapack " + DATAPACK_ID);
        }
        server.reloadResources(repository.getSelectedIds());
    }

    public static Path overrideFile(MinecraftServer server, ResourceLocation tableId) {
        Path data = datapackDirectory(server).resolve("data")
                .resolve(tableId.getNamespace())
                .resolve("loot_tables");
        return data.resolve(tableId.getPath() + ".json").normalize();
    }

    private static void writeOverride(MinecraftServer server, ResourceLocation tableId, String json)
            throws IOException {
        Path file = overrideFile(server, tableId);
        Path dataRoot = datapackDirectory(server).resolve("data").normalize();
        if (!file.startsWith(dataRoot)) {
            throw new IOException("refusing to write outside datapack data directory");
        }
        Files.createDirectories(file.getParent());
        writeString(file, json, StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        Path meta = datapackDirectory(server).resolve("pack.mcmeta");
        if (!Files.isRegularFile(meta)) {
            Files.createDirectories(meta.getParent());
            writeString(meta, "{\n  \"pack\": {\n    \"pack_format\": 5,\n"
                    + "    \"description\": \"Infinity What Loot Studio\"\n  }\n}\n");
        }
        reload(server);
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

    private static void writeString(Path file, String value, StandardOpenOption... options) throws IOException {
        Files.write(file, value.getBytes(StandardCharsets.UTF_8), options);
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
