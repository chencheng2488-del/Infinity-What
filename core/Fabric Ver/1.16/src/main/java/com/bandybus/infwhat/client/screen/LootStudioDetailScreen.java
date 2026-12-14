package com.bandybus.infwhat.client.screen;

import static net.minecraft.class_332.method_25294;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.network.LootStudioNetworking;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1297;
import net.minecraft.class_1299;
import net.minecraft.class_1309;
import net.minecraft.class_1799;
import net.minecraft.class_2378;
import net.minecraft.class_2585;
import net.minecraft.class_2960;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_490;

/** Drop editor for one entity: left model, right drop list, bottom CRUD fields. */
public class LootStudioDetailScreen extends class_437 {

    private static final int PANEL_W = 260;
    private static final int PANEL_H = 190;
    private static final int ROW_H = 18;
    private static final int VISIBLE = 5;

    private static final int PANEL_BG = 0xE012171A;
    private static final int PANEL_BORDER = 0xFF070B0E;
    private static final int ROW_SELECTED = 0xFF256B43;
    private static final int ROW_HOVER = 0xFF303B42;
    private static final int TEXT = 0xFFF0F5F7;
    private static final int TEXT_MUTED = 0xFF7A8A92;
    private static final int TEXT_ACCENT = 0xFF7FD08A;

    private final class_1299<?> entityType;
    private final class_2960 tableId;
    private final List<DropRow> drops = new ArrayList<>();
    private class_1309 preview;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int visibleRows;
    private int scroll;
    private int selected = -1;
    private int lastClicked = -1;
    private long lastClickTime;
    private String status = "Loading drops...";
    private String rawJson = "{}";
    private class_342 itemField;
    private class_342 weightField;
    private class_342 minField;
    private class_342 maxField;

    public LootStudioDetailScreen(class_1299<?> entityType) {
        super(new class_2585("生物掉落表编辑器 · 掉落"));
        this.entityType = entityType;
        this.tableId = LootStudioService.defaultLootTable(entityType);
    }

    @Override
    protected void method_25426() {
        this.panelW = Math.min(PANEL_W, this.field_22789 - 8);
        this.panelH = Math.max(120, this.field_22790 - 8);
        this.left = (this.field_22789 - panelW) / 2;
        this.top = (this.field_22790 - panelH) / 2;
        this.visibleRows = Math.max(1, Math.min(VISIBLE, (panelH - 92) / ROW_H));
        this.preview = createPreview();
        int fieldY = top + panelH - 40;
        int buttonY = top + panelH - 20;
        this.itemField = addField(left + 6, fieldY, 76, "minecraft:diamond");
        this.weightField = addField(left + 86, fieldY, 26, "1");
        this.minField = addField(left + 114, fieldY, 26, "1");
        this.maxField = addField(left + 142, fieldY, 26, "1");
        method_25411(new class_4185(left + 178, fieldY - 1, 76, 18, new class_2585("Add"), b -> addDrop()));
        method_25411(new class_4185(left + 4, buttonY, 42, 18, new class_2585("Save"), b -> saveDrop()));
        method_25411(new class_4185(left + 48, buttonY, 40, 18, new class_2585("Del"), b -> deleteDrop()));
        method_25411(new class_4185(left + 90, buttonY, 44, 18, new class_2585("JSON"), b -> openJsonEditor(false)));
        method_25411(new class_4185(left + 136, buttonY, 58, 18, new class_2585("Complex"), b -> openJsonEditor(true)));
        method_25411(new class_4185(left + 196, buttonY, 58, 18, new class_2585("Back"), b ->
                        class_310.method_1551().method_1507(new LootStudioScreen())));
        if (class_310.method_1551().method_1562() != null) {
            LootStudioNetworking.sendLootStudioAction("read", class_1299.method_5890(entityType).toString(),
                    "", "", 0, 0, 0);
        }
    }

    private class_342 addField(int x, int y, int width, String value) {
        class_342 field = new class_342(this.field_22793, x, y, width, 18, new class_2585(""));
        field.method_1852(value);
        field.method_1880(128);
        method_25411(field);
        return field;
    }

    private int previewScale(class_1309 entity, int base) {
        float height = Math.max(0.5F, entity.method_17682());
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    private class_1309 createPreview() {
        try {
            class_1297 entity = entityType.method_5883(class_310.method_1551().field_1687);
            return entity instanceof class_1309 ? (class_1309) entity : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    public void acceptData(String table, String json) {
        if (!table.equals(tableId.toString())) {
            return;
        }
        rawJson = json;
        drops.clear();
        selected = -1;
        try {
            JsonElement parsed = new JsonParser().parse(json);
            if (!parsed.isJsonObject()) {
                status = "Invalid loot table JSON";
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            for (int p = 0; p < pools.size(); p++) {
                JsonObject pool = pools.get(p).getAsJsonObject();
                JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                        ? pool.getAsJsonArray("entries") : new JsonArray();
                for (int i = 0; i < entries.size(); i++) {
                    drops.add(parseEntry(p, i, entries.get(i)));
                }
            }
            status = drops.isEmpty() ? "No drops. Add one below." : drops.size() + " drop(s)";
        } catch (RuntimeException error) {
            status = "Invalid loot table: " + error.getMessage();
        }
    }

    private DropRow parseEntry(int poolIndex, int index, JsonElement element) {
        if (!element.isJsonObject()) {
            return new DropRow(poolIndex, index, "minecraft:air", 1, 1, 1, true, "");
        }
        JsonObject entry = element.getAsJsonObject();
        String type = entry.has("type") ? entry.get("type").getAsString() : "";
        String item = entry.has("name") ? entry.get("name").getAsString() : "";
        int weight = entry.has("weight") ? entry.get("weight").getAsInt() : 1;
        int min = 1;
        int max = 1;
        if (entry.has("functions") && entry.get("functions").isJsonArray()) {
            for (JsonElement function : entry.getAsJsonArray("functions")) {
                if (!function.isJsonObject()) continue;
                JsonObject fn = function.getAsJsonObject();
                if (fn.has("function") && "minecraft:set_count".equals(fn.get("function").getAsString())
                        && fn.has("count") && fn.get("count").isJsonObject()) {
                    JsonObject count = fn.getAsJsonObject("count");
                    if (count.has("min")) min = count.get("min").getAsInt();
                    if (count.has("max")) max = count.get("max").getAsInt();
                }
            }
        }
        boolean complex = !"minecraft:item".equals(type) || item.isEmpty();
        return new DropRow(poolIndex, index, item, weight, min, max, complex, type);
    }

    private void openJsonEditor(boolean complexForm) {
        class_310.method_1551().method_1507(new LootStudioJsonEditorScreen(
                entityType, tableId, rawJson, complexForm));
    }

    private void addDrop() {
        try {
            int weight = Integer.parseInt(weightField.method_1882().trim());
            int min = Integer.parseInt(minField.method_1882().trim());
            int max = Integer.parseInt(maxField.method_1882().trim());
            LootStudioNetworking.sendLootStudioAction("add", class_1299.method_5890(entityType).toString(),
                    itemField.method_1882().trim(), "", -1, weight, min, max);
            status = "Adding...";
        } catch (NumberFormatException error) {
            status = "Weight/min/max must be integers.";
        }
    }

    private void saveDrop() {
        if (selected < 0 || selected >= drops.size()) {
            status = "Select a drop first.";
            return;
        }
        DropRow row = drops.get(selected);
        if (row.complex) {
            status = "Complex entries are read-only in the GUI; use JSON import.";
            return;
        }
        try {
            int weight = Integer.parseInt(weightField.method_1882().trim());
            int min = Integer.parseInt(minField.method_1882().trim());
            int max = Integer.parseInt(maxField.method_1882().trim());
            LootStudioNetworking.sendLootStudioAction("update", class_1299.method_5890(entityType).toString(),
                    itemField.method_1882().trim(), "", row.index, weight, min, max);
            status = "Saving...";
        } catch (NumberFormatException error) {
            status = "Weight/min/max must be integers.";
        }
    }

    private void deleteDrop() {
        if (selected < 0 || selected >= drops.size()) {
            status = "Select a drop first.";
            return;
        }
        DropRow row = drops.get(selected);
        try {
            JsonObject root = new JsonParser().parse(rawJson).getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            if (row.poolIndex >= pools.size() || !pools.get(row.poolIndex).isJsonObject()) {
                status = "Pool not found.";
                return;
            }
            JsonArray entries = pools.get(row.poolIndex).getAsJsonObject()
                    .has("entries") && pools.get(row.poolIndex).getAsJsonObject()
                    .get("entries").isJsonArray()
                    ? pools.get(row.poolIndex).getAsJsonObject().getAsJsonArray("entries")
                    : new JsonArray();
            if (row.index >= entries.size()) {
                status = "Entry not found.";
                return;
            }
            entries.remove(row.index);
            rawJson = new GsonBuilder().setPrettyPrinting().create().toJson(root);
            LootStudioNetworking.sendLootStudioSaveJson(class_1299.method_5890(entityType).toString(), rawJson);
            selected = -1;
            acceptData(tableId.toString(), rawJson);
            status = "Deleted entry " + row.index;
        } catch (RuntimeException error) {
            status = "Delete failed: " + error.getMessage();
        }
    }

    private int rowAt(double mouseX, double mouseY) {
        int first = Math.min(scroll, Math.max(0, drops.size() - visibleRows));
        int last = Math.min(drops.size(), first + visibleRows);
        for (int i = first; i < last; i++) {
            int y = top + 46 + (i - first) * ROW_H;
            if (mouseX >= left + 94 && mouseX < left + panelW - 6
                    && mouseY >= y && mouseY < y + ROW_H - 1) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void method_25394(class_4587 graphics, int mouseX, int mouseY, float partialTick) {
        this.method_25420(graphics);
        method_25294(graphics, left - 1, top - 1, left + panelW + 1, top + panelH + 1, PANEL_BORDER);
        method_25294(graphics, left, top, left + panelW, top + panelH, PANEL_BG);
        this.field_22793.method_27517(graphics, new class_2585("生物掉落表编辑器 · 掉落"), left + 8, top + 7, TEXT_ACCENT);
        if (preview != null) {
            int modelScale = previewScale(preview, 24);
            preview.field_6012 = 0;
            preview.method_18800(0, 0, 0);
            preview.field_6031 = 0;
            preview.field_5965 = 0;
            preview.field_6241 = 0;
            preview.field_6283 = 0;
            preview.field_6225 = 0.0F;
            ;
            try {
                class_490.method_2486(left + 45, top + 105, modelScale, (float) (left + 45) - (float) mouseX, (float) (top + 105) - (float) mouseY, preview);
            } catch (RuntimeException ignored) {
                // Animated/block renderers may require a live level; skip preview only.
            } finally {
                ;
            }
        }
        this.field_22793.method_1720(graphics, entityType.method_5897().getString(), left + 6, top + 22, TEXT);
        this.field_22793.method_1720(graphics, tableId.toString(), left + 6, top + 34, TEXT_MUTED);
        int fieldY = top + panelH - 40;
        this.field_22793.method_1720(graphics, "物品ID", left + 6, fieldY - 9, TEXT_MUTED);
        this.field_22793.method_1720(graphics, "权重", left + 86, fieldY - 9, TEXT_MUTED);
        this.field_22793.method_1720(graphics, "最少", left + 114, fieldY - 9, TEXT_MUTED);
        this.field_22793.method_1720(graphics, "最多", left + 142, fieldY - 9, TEXT_MUTED);
        this.field_22793.method_1720(graphics, status, left + 6, top + panelH - 58, TEXT_MUTED);

        int first = Math.min(scroll, Math.max(0, drops.size() - visibleRows));
        int last = Math.min(drops.size(), first + visibleRows);
        for (int i = first; i < last; i++) {
            DropRow row = drops.get(i);
            int y = top + 46 + (i - first) * ROW_H;
            boolean hovered = rowAt(mouseX, mouseY) == i;
            if (i == selected) {
                method_25294(graphics, left + 94, y, left + panelW - 6, y + ROW_H - 1, ROW_SELECTED);
            } else if (hovered) {
                method_25294(graphics, left + 94, y, left + panelW - 6, y + ROW_H - 1, ROW_HOVER);
            }
            class_1799 stack = row.stack();
            class_310.method_1551().method_1480().method_4010(stack, left + 96, y + 1);
            this.field_22793.method_1720(graphics, clip(row.label(), 78), left + 116, y + 5, TEXT);
            String meta = "池" + row.poolIndex
                    + (row.complex ? " · " + shortKind(row.kind)
                    : (" · 权" + row.weight + " " + row.min + ".." + row.max));
            this.field_22793.method_1720(graphics, clip(meta, 54), left + 198, y + 5, TEXT_MUTED);
        }
        if (drops.size() > visibleRows) {
            this.field_22793.method_1720(graphics, (first + 1) + "/" + drops.size(), left + panelW - 40, top + 7, TEXT_MUTED);
        }
        super.method_25394(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                long now = System.currentTimeMillis();
                boolean doubleClick = index == lastClicked && now - lastClickTime < 320L;
                lastClicked = index;
                lastClickTime = now;
                selected = index;
                DropRow row = drops.get(index);
                if (doubleClick) {
                    openJsonEditor(false);
                    return true;
                }
                if (row.complex) {
                    status = "复杂条目已选中；双击进入 JSON，Delete 删除";
                    return true;
                }
                itemField.method_1852(row.item);
                weightField.method_1852(Integer.toString(row.weight));
                minField.method_1852(Integer.toString(row.min));
                maxField.method_1852(Integer.toString(row.max));
                return true;
            }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    @Override
    public boolean method_25401(double mouseX, double mouseY, double delta) {
        if (drops.size() > visibleRows) {
            scroll = Math.max(0, Math.min(drops.size() - visibleRows, scroll + (delta < 0 ? 1 : -1)));
            return true;
        }
        return super.method_25401(mouseX, mouseY, delta);
    }

    private String clip(String text, int maxWidth) {
        if (field_22793.method_1727(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (field_22793.method_1727(out.toString() + text.charAt(i)) > maxWidth - field_22793.method_1727("...")) {
                break;
            }
            out.append(text.charAt(i));
        }
        return out.append("...").toString();
    }

    private static String shortKind(String kind) {
        if (kind == null || kind.isEmpty()) {
            return "complex";
        }
        String value = kind.startsWith("minecraft:") ? kind.substring(10) : kind;
        return value.length() > 12 ? value.substring(0, 12) + "..." : value;
    }

    private static final class DropRow {
        final int poolIndex;
        final int index;
        final String item;
        final int weight;
        final int min;
        final int max;
        final boolean complex;
        final String kind;

        DropRow(int poolIndex, int index, String item, int weight, int min, int max,
                boolean complex, String kind) {
            this.poolIndex = poolIndex;
            this.index = index;
            this.item = item;
            this.weight = weight;
            this.min = min;
            this.max = max;
            this.complex = complex;
            this.kind = kind;
        }

        private class_1799 stack() {
            class_2960 id = class_2960.method_12829(item);
            return id == null ? class_1799.field_8037
                    : class_2378.field_11142.method_17966(id).map(class_1799::new).orElse(class_1799.field_8037);
        }

        private String label() {
            if (complex) return "复杂条目";
            class_2960 id = class_2960.method_12829(item);
            if (id == null) return item;
            return class_2378.field_11142.method_17966(id)
                    .map(item -> item.method_7848().getString())
                    .orElse(item);
        }
    }
}
