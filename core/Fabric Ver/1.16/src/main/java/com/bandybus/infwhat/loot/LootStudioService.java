package com.bandybus.infwhat.loot;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.class_1299;
import net.minecraft.class_2378;
import net.minecraft.class_2960;
import net.minecraft.class_3283;
import net.minecraft.class_3298;
import net.minecraft.class_3300;
import net.minecraft.class_5218;
import net.minecraft.server.MinecraftServer;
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

    public static class_2960 defaultLootTable(class_1299<?> type) {
        class_2960 table = type.method_16351();
        if (table == null || "minecraft:empty".equals(table.toString())) {
            return null;
        }
        return table;
    }

    public static List<class_1299<?>> listEntities() {
        return class_2378.field_11145.method_10220()
                .filter(type -> defaultLootTable(type) != null)
                .sorted(Comparator.comparing(type -> class_1299.method_5890(type).toString()))
                .collect(Collectors.toList());
    }

    public static Path exportDirectory(MinecraftServer server) {
        return server.method_3831().toPath()
                .resolve("config")
                .resolve("infwhat-loot-studio");
    }

    public static Path datapackDirectory(MinecraftServer server) {
        return server.method_27050(class_5218.field_24188)
                .resolve("datapacks")
                .resolve(DATAPACK_NAME);
    }

    public static String readSourceJson(MinecraftServer server, class_2960 tableId) throws IOException {
        class_2960 resourceId = new class_2960(
                tableId.method_12836(), "loot_tables/" + tableId.method_12832() + ".json");
        class_3300 manager = resourceManager(server);
        if (manager == null) {
            return emptyTableJson();
        }
        class_3298 resource;
        try {
            resource = manager.method_14486(resourceId);
        } catch (IOException missing) {
            return emptyTableJson();
        }
        if (resource == null) {
            return emptyTableJson();
        }
        try (InputStream in = resource.method_14482()) {
            return readAll(in);
        }
    }

    private static class_3300 resourceManager(MinecraftServer server) {
        try {
            java.lang.reflect.Field field = MinecraftServer.class.getDeclaredField("resources");
            field.setAccessible(true);
            Object resources = field.get(server);
            if (resources instanceof net.minecraft.class_5350) {
                return ((net.minecraft.class_5350) resources).method_29474();
            }
        } catch (ReflectiveOperationException | RuntimeException ignored) {
            // Fall through to the empty table below.
        }
        return null;
    }

    public static void export(MinecraftServer server, class_2960 tableId, String name) throws IOException {
        String json = readSourceJson(server, tableId);
        JsonElement parsed = new JsonParser().parse(json);
        Path dir = exportDirectory(server);
        Files.createDirectories(dir);
        Path file = dir.resolve(safeName(name));
        writeString(file, GSON.toJson(parsed), StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);
    }

    public static void importJson(MinecraftServer server, class_2960 tableId, String name) throws IOException {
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

    public static void setSimpleDrop(MinecraftServer server, class_2960 tableId, class_2960 item,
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

    public static void clear(MinecraftServer server, class_2960 tableId) throws IOException {
        writeOverride(server, tableId, emptyTableJson());
    }

    public static void writeJsonOverride(MinecraftServer server, class_2960 tableId, String json)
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

    public static String readTableJson(MinecraftServer server, class_2960 tableId) throws IOException {
        return readSourceJson(server, tableId);
    }

    public static void addSimpleEntry(MinecraftServer server, class_2960 tableId,
                                      class_2960 item, int weight, int min, int max) throws IOException {
        JsonObject root = parseRoot(readSourceJson(server, tableId));
        JsonArray entries = firstPoolEntries(root);
        entries.add(itemEntry(item, weight, min, max));
        writeOverride(server, tableId, GSON.toJson(root));
    }

    public static void updateSimpleEntry(MinecraftServer server, class_2960 tableId, int index,
                                         class_2960 item, int weight, int min, int max) throws IOException {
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

    public static void removeEntry(MinecraftServer server, class_2960 tableId, int index) throws IOException {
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

    private static JsonObject itemEntry(class_2960 item, int weight, int min, int max) {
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

    public static boolean reset(MinecraftServer server, class_2960 tableId) throws IOException {
        Path file = overrideFile(server, tableId);
        boolean removed = Files.deleteIfExists(file);
        reload(server);
        return removed;
    }

    public static void reload(MinecraftServer server) throws IOException {
        class_3283 repository = server.method_3836();
        repository.method_14445();
        if (!repository.method_29210().contains(DATAPACK_ID)) {
            List<String> selected = new ArrayList<>(repository.method_29210());
            selected.add(DATAPACK_ID);
            repository.method_14447(selected);
        }
        if (!repository.method_29210().contains(DATAPACK_ID)) {
            throw new IOException("could not select datapack " + DATAPACK_ID);
        }
        server.method_29439(repository.method_29210());
    }

    public static Path overrideFile(MinecraftServer server, class_2960 tableId) {
        Path data = datapackDirectory(server).resolve("data")
                .resolve(tableId.method_12836())
                .resolve("loot_tables");
        return data.resolve(tableId.method_12832() + ".json").normalize();
    }

    private static void writeOverride(MinecraftServer server, class_2960 tableId, String json)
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
