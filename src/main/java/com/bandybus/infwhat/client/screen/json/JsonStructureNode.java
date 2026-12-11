package com.bandybus.infwhat.client.screen.json;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Read-only structural model of a loot-table JSON document. */
public final class JsonStructureNode {
    private final String label;
    private final String path;
    private final int lineHint;
    private final List<JsonStructureNode> children = new ArrayList<>();
    private boolean expanded = true;

    public JsonStructureNode(String label, String path, int lineHint) {
        this.label = label;
        this.path = path;
        this.lineHint = lineHint;
    }

    public String label() {
        return label;
    }

    public String path() {
        return path;
    }

    public int lineHint() {
        return lineHint;
    }

    public List<JsonStructureNode> children() {
        return Collections.unmodifiableList(children);
    }

    public boolean expanded() {
        return expanded;
    }

    public void toggle() {
        expanded = !expanded;
    }

    public void add(JsonStructureNode child) {
        children.add(child);
    }

    public static JsonStructureNode build(String json) {
        JsonStructureNode root = new JsonStructureNode("掉落表", "$", 0);
        try {
            JsonElement parsed = JsonParser.parseString(json);
            if (parsed.isJsonObject()) {
                appendObject(root, parsed.getAsJsonObject(), "$", 0);
            }
        } catch (RuntimeException ignored) {
            // The editor still shows the syntax error; structure is best-effort.
        }
        return root;
    }

    private static void appendObject(JsonStructureNode parent, JsonObject object, String path, int depth) {
        if (depth > 16) {
            return;
        }
        if (object.has("pools") && object.get("pools").isJsonArray()) {
            JsonArray pools = object.getAsJsonArray("pools");
            for (int p = 0; p < pools.size(); p++) {
                JsonStructureNode poolNode = new JsonStructureNode(
                        "池[" + p + "]", path + ".pools[" + p + "]", 0);
                parent.add(poolNode);
                JsonElement pool = pools.get(p);
                if (pool.isJsonObject()) {
                    JsonObject poolObject = pool.getAsJsonObject();
                    if (poolObject.has("rolls") && poolObject.get("rolls").isJsonPrimitive()) {
                        poolNode.add(new JsonStructureNode(
                                "抽取次数: " + poolObject.get("rolls").getAsString(),
                                poolNode.path() + ".rolls", 0));
                    }
                    if (poolObject.has("conditions") && poolObject.get("conditions").isJsonArray()) {
                        JsonArray conditions = poolObject.getAsJsonArray("conditions");
                        for (int c = 0; c < conditions.size(); c++) {
                            JsonElement condition = conditions.get(c);
                            String conditionName = condition.isJsonObject()
                                    && condition.getAsJsonObject().has("condition")
                                    ? condition.getAsJsonObject().get("condition").getAsString() : "?";
                            poolNode.add(new JsonStructureNode("条件: " + zhCondition(conditionName) + " (" + conditionName + ")",
                                    poolNode.path() + ".conditions[" + c + "]", 0));
                        }
                    }
                    if (poolObject.has("entries") && poolObject.get("entries").isJsonArray()) {
                        JsonArray entries = poolObject.getAsJsonArray("entries");
                        for (int e = 0; e < entries.size(); e++) {
                            JsonStructureNode entryNode = new JsonStructureNode(
                                    "条目[" + e + "]", poolNode.path() + ".entries[" + e + "]", 0);
                            poolNode.add(entryNode);
                            appendEntry(entryNode, entries.get(e), entryNode.path(), depth + 1);
                        }
                    }
                }
            }
        }
    }

    private static void appendEntry(JsonStructureNode node, JsonElement element, String path, int depth) {
        if (!element.isJsonObject() || depth > 16) {
            return;
        }
        JsonObject entry = element.getAsJsonObject();
        String type = entry.has("type") ? entry.get("type").getAsString() : "unknown";
        node.add(new JsonStructureNode("类型: " + zhType(type) + " (" + type + ")", path + ".type", 0));
        if (entry.has("name")) {
            node.add(new JsonStructureNode("名称: " + entry.get("name").getAsString(), path + ".name", 0));
        }
        if (entry.has("weight") && entry.get("weight").isJsonPrimitive()) {
            node.add(new JsonStructureNode("权重: " + entry.get("weight").getAsString(),
                    path + ".weight", 0));
        }
        if (entry.has("children") && entry.get("children").isJsonArray()) {
            JsonArray children = entry.getAsJsonArray("children");
            for (int i = 0; i < children.size(); i++) {
                JsonStructureNode child = new JsonStructureNode("子项[" + i + "]",
                        path + ".children[" + i + "]", 0);
                node.add(child);
                appendEntry(child, children.get(i), child.path(), depth + 1);
            }
        }
        if (entry.has("functions") && entry.get("functions").isJsonArray()) {
            JsonArray functions = entry.getAsJsonArray("functions");
            for (int i = 0; i < functions.size(); i++) {
                JsonElement function = functions.get(i);
                String name = function.isJsonObject() && function.getAsJsonObject().has("function")
                        ? function.getAsJsonObject().get("function").getAsString() : "?";
                node.add(new JsonStructureNode("函数: " + zhFunction(name) + " (" + name + ")",
                        path + ".functions[" + i + "]", 0));
            }
        }
        if (entry.has("conditions") && entry.get("conditions").isJsonArray()) {
            JsonArray conditions = entry.getAsJsonArray("conditions");
            for (int i = 0; i < conditions.size(); i++) {
                JsonElement condition = conditions.get(i);
                String name = condition.isJsonObject() && condition.getAsJsonObject().has("condition")
                        ? condition.getAsJsonObject().get("condition").getAsString() : "?";
                node.add(new JsonStructureNode("条件: " + zhCondition(name) + " (" + name + ")",
                        path + ".conditions[" + i + "]", 0));
            }
        }
    }

    private static String zhType(String id) {
        String key = strip(id);
        switch (key) {
            case "item": return "物品";
            case "loot_table": return "引用掉落表";
            case "alternatives": return "备选链";
            case "group": return "组";
            case "sequence": return "顺序";
            case "empty": return "空";
            default: return "未知类型";
        }
    }

    private static String zhFunction(String id) {
        String key = strip(id);
        switch (key) {
            case "set_count": return "设置数量";
            case "looting_enchant": return "抢夺加成";
            case "furnace_smelt": return "烧炼";
            case "set_damage": return "设置耐久";
            case "set_nbt": return "设置NBT";
            case "enchant_randomly": return "随机附魔";
            case "enchant_with_levels": return "等级附魔";
            case "set_name": return "设置名称";
            case "explosion_decay": return "爆炸衰减";
            default: return "函数";
        }
    }

    private static String zhCondition(String id) {
        String key = strip(id);
        switch (key) {
            case "killed_by_player": return "玩家击杀";
            case "random_chance": return "随机概率";
            case "random_chance_with_looting": return "抢夺随机概率";
            case "entity_properties": return "实体属性";
            case "survives_explosion": return "爆炸后存活";
            case "block_state_property": return "方块状态";
            case "damage_source_properties": return "伤害来源";
            case "inverted": return "取反";
            default: return "条件";
        }
    }

    private static String strip(String id) {
        return id != null && id.startsWith("minecraft:") ? id.substring(10) : id;
    }
}
