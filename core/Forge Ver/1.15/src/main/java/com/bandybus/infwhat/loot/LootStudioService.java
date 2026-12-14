package com.bandybus.infwhat.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.util.registry.Registry;
import net.minecraft.util.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.resources.ResourcePackList;
import net.minecraft.resources.ResourcePackInfo;
import net.minecraft.resources.IResource;
import net.minecraft.resources.IResourceManager;
import net.minecraft.entity.EntityType;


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
        List<EntityType<?>> result = new ArrayList<>();
        for (EntityType<?> type : Registry.ENTITY_TYPE) {
            if (defaultLootTable(type) != null) {
                result.add(type);
            }
        }
        result.sort(Comparator.comparing(type -> getRegistryName(type).toString()));
        return result;
    }
    public static Path exportDirectory(MinecraftServer server) {
        return server.getServerDirectory().toPath()
                .resolve("config")
                .resolve("infwhat-loot-studio");
    }

    public static Path datapackDirectory(MinecraftServer server) {
        return com.bandybus.infwhat.util.Compat.worldDirectory(server)
                .resolve("datapacks")
                .resolve(DATAPACK_NAME);
    }

    public static String readSourceJson(MinecraftServer server, ResourceLocation tableId) throws IOException {
        ResourceLocation resourceId = new ResourceLocation(
                tableId.getNamespace(), "loot_tables/" + tableId.getPath() + ".json");
        IResourceManager manager = server.getResources();
        IResource resource;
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

    public static void export(MinecraftServer server, ResourceLocation tableId, String name) throws IOException {
        String json = readSourceJson(server, tableId);
        JsonElement parsed = new JsonParser().parse(json);
        Path dir = exportDirectory(server);
        Files.createDirectories(dir);
        Path file = dir.resolve(safeName(name));
        writeString(file, GSON.toJson(parsed),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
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
        if (json == null || json.length() > 1048576) {
            throw new IOException("JSON too large");
        }
        com.google.gson.JsonElement parsed = new com.google.gson.JsonParser().parse(json);
        if (!parsed.isJsonObject()) {
            throw new IOException("loot table must be a JSON object");
        }
        if (!parsed.getAsJsonObject().has("pools")) {
            parsed.getAsJsonObject().add("pools", new com.google.gson.JsonArray());
        }
        writeOverride(server, tableId, GSON.toJson(parsed));
    }

    public static String readTableJson(MinecraftServer server, ResourceLocation tableId) throws IOException {
        Path override = overrideFile(server, tableId);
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
        if (!existing.has("type") || !"minecraft:item".equals(existing.get("type").getAsString())) {
            throw new IOException("only simple minecraft:item entries can be edited in the GUI");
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
        ResourcePackList<ResourcePackInfo> repository = server.getPackRepository();
        repository.reload();
        boolean selected = false;
        for (ResourcePackInfo info : repository.getSelected()) {
            if (DATAPACK_ID.equals(info.getId())) {
                selected = true;
                break;
            }
        }
        if (!selected) {
            ResourcePackInfo pack = repository.getPack(DATAPACK_ID);
            if (pack != null) {
                List<ResourcePackInfo> packs = new ArrayList<>(repository.getSelected());
                packs.add(pack);
                repository.setSelected(packs);
            }
        }
        server.reloadResources();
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
        writeString(file, json,
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
        Path meta = datapackDirectory(server).resolve("pack.mcmeta");
        if (!Files.isRegularFile(meta)) {
            Files.createDirectories(meta.getParent());
            writeString(meta, "{\n  \"pack\": {\n    \"pack_format\": 15,\n"
                    + "    \"description\": \"Infinity What Loot Studio\"\n  }\n}\n");
        }
        reload(server);
    }

    private static ResourceLocation getRegistryName(EntityType<?> type) {
        return type.getRegistryName();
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

    private static void writeString(Path file, String value) throws IOException {
        Files.write(file, value.getBytes(StandardCharsets.UTF_8),
                StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    private static void writeString(Path file, String value, StandardOpenOption... options) throws IOException {
        writeString(file, value);
    }

    private static void writeString(Path file, String value, java.nio.charset.Charset ignored,
                                    StandardOpenOption... options) throws IOException {
        writeString(file, value);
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
