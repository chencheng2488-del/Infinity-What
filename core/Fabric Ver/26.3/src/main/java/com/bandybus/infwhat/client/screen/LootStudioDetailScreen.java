package com.bandybus.infwhat.client.screen;

import net.minecraft.client.input.MouseButtonEvent;

import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.network.ModNetworking;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntitySpawnRequest;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import com.mojang.blaze3d.platform.InputConstants;

import java.util.ArrayList;
import java.util.List;

/** Drop editor for one entity: left model, right drop list, bottom CRUD fields. */
public class LootStudioDetailScreen extends Screen {
    private int nextPreviewId = -1;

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

    private final EntityType<?> entityType;
    private final Identifier tableId;
    private final List<DropRow> drops = new ArrayList<>();
    private LivingEntity preview;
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
    private EditBox itemField;
    private EditBox weightField;
    private EditBox minField;
    private EditBox maxField;

    public LootStudioDetailScreen(EntityType<?> entityType) {
        super(Component.literal("生物掉落表编辑器 · 掉落"));
        this.entityType = entityType;
        this.tableId = LootStudioService.defaultLootTable(entityType);
    }

    @Override
    protected void init() {
        this.panelW = Math.min(PANEL_W, this.width - 8);
        this.panelH = Math.max(120, this.height - 8);
        this.left = (this.width - panelW) / 2;
        this.top = (this.height - panelH) / 2;
        this.visibleRows = Math.max(1, Math.min(VISIBLE, (panelH - 92) / ROW_H));
        this.preview = createPreview();
        int fieldY = top + panelH - 40;
        int buttonY = top + panelH - 20;
        this.itemField = addField(left + 6, fieldY, 76, "minecraft:diamond");
        this.weightField = addField(left + 86, fieldY, 26, "1");
        this.minField = addField(left + 114, fieldY, 26, "1");
        this.maxField = addField(left + 142, fieldY, 26, "1");
        addRenderableWidget(Button.builder(Component.literal("Add"), b -> addDrop())
                .bounds(left + 178, fieldY - 1, 76, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Save"), b -> saveDrop())
                .bounds(left + 4, buttonY, 42, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Del"), b -> deleteDrop())
                .bounds(left + 48, buttonY, 40, 18).build());
        addRenderableWidget(Button.builder(Component.literal("JSON"), b -> openJsonEditor(false))
                .bounds(left + 90, buttonY, 44, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Complex"), b -> openJsonEditor(true))
                .bounds(left + 136, buttonY, 58, 18).build());
        addRenderableWidget(Button.builder(Component.literal("Back"), b ->
                        Minecraft.getInstance().gui.setScreen(new LootStudioScreen()))
                .bounds(left + 196, buttonY, 58, 18).build());
        if (Minecraft.getInstance().getConnection() != null) {
            ModNetworking.sendLootStudioAction("read", EntityType.getKey(entityType).toString(),
                    "", "", 0, 0, 0);
        }
    }

    private EditBox addField(int x, int y, int width, String value) {
        EditBox field = new EditBox(this.font, x, y, width, 18, Component.empty());
        field.setValue(value);
        field.setMaxLength(128);
        addRenderableWidget(field);
        return field;
    }

    private int previewScale(LivingEntity entity, int base) {
        float height = Math.max(0.5F, entity.getBbHeight());
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    private LivingEntity createPreview() {
        try {
            Entity entity = entityType.create(Minecraft.getInstance().level, new EntitySpawnRequest(EntitySpawnReason.MOB_SUMMONED, true));
            if (!(entity instanceof LivingEntity living)) {
                return null;
            }
            living.setId(nextPreviewId--);
            return living;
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
            JsonElement parsed = JsonParser.parseString(json);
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
        Minecraft.getInstance().gui.setScreen(new LootStudioJsonEditorScreen(
                entityType, tableId, rawJson, complexForm));
    }

    private void addDrop() {
        try {
            int weight = Integer.parseInt(weightField.getValue().trim());
            int min = Integer.parseInt(minField.getValue().trim());
            int max = Integer.parseInt(maxField.getValue().trim());
            ModNetworking.sendLootStudioAction("add", EntityType.getKey(entityType).toString(),
                    itemField.getValue().trim(), "", -1, weight, min, max);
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
            int weight = Integer.parseInt(weightField.getValue().trim());
            int min = Integer.parseInt(minField.getValue().trim());
            int max = Integer.parseInt(maxField.getValue().trim());
            ModNetworking.sendLootStudioAction("update", EntityType.getKey(entityType).toString(),
                    itemField.getValue().trim(), "", row.index, weight, min, max);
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
            JsonObject root = JsonParser.parseString(rawJson).getAsJsonObject();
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
            ModNetworking.sendLootStudioSaveJson(EntityType.getKey(entityType).toString(), rawJson);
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
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.text(this.font, Component.literal("生物掉落表编辑器 · 掉落"),
                left + 8, top + 7, TEXT_ACCENT);
        graphics.text(this.font, entityType.getDescription().getString(),
                left + 6, top + 22, TEXT);
        graphics.text(this.font, tableId.toString(), left + 6, top + 34, TEXT_MUTED);
        int fieldY = top + panelH - 40;
        graphics.text(this.font, "物品ID", left + 6, fieldY - 9, TEXT_MUTED);
        graphics.text(this.font, "权重", left + 86, fieldY - 9, TEXT_MUTED);
        graphics.text(this.font, "最少", left + 114, fieldY - 9, TEXT_MUTED);
        graphics.text(this.font, "最多", left + 142, fieldY - 9, TEXT_MUTED);
        graphics.text(this.font, status, left + 6, top + panelH - 58, TEXT_MUTED);

        int first = Math.min(scroll, Math.max(0, drops.size() - visibleRows));
        int last = Math.min(drops.size(), first + visibleRows);
        for (int i = first; i < last; i++) {
            DropRow row = drops.get(i);
            int y = top + 46 + (i - first) * ROW_H;
            boolean hovered = rowAt(mouseX, mouseY) == i;
            if (i == selected) {
                graphics.fill(left + 94, y, left + panelW - 6, y + ROW_H - 1, ROW_SELECTED);
            } else if (hovered) {
                graphics.fill(left + 94, y, left + panelW - 6, y + ROW_H - 1, ROW_HOVER);
            }
            ItemStack stack = row.stack();
            graphics.item(stack, left + 96, y + 1);
            graphics.text(this.font, clip(row.label(), 78), left + 116, y + 5, TEXT);
            String meta = "池" + row.poolIndex
                    + (row.complex ? " · " + shortKind(row.kind)
                    : (" · 权" + row.weight + " " + row.min + ".." + row.max));
            graphics.text(this.font, clip(meta, 54), left + 198, y + 5, TEXT_MUTED);
        }
        if (drops.size() > visibleRows) {
            graphics.text(this.font, (first + 1) + "/" + drops.size(),
                    left + panelW - 40, top + 7, TEXT_MUTED);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = switch (event.button()) { case 1 -> 0; case 3 -> 1; default -> event.button(); };
        if (button == 0) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                long now = System.currentTimeMillis();
                boolean isDoubleClick = index == lastClicked && now - lastClickTime < 320L;
                lastClicked = index;
                lastClickTime = now;
                selected = index;
                DropRow row = drops.get(index);
                if (isDoubleClick) {
                    openJsonEditor(false);
                    return true;
                }
                if (row.complex) {
                    status = "复杂条目已选中；双击进入 JSON，Delete 删除";
                    return true;
                }
                itemField.setValue(row.item);
                weightField.setValue(Integer.toString(row.weight));
                minField.setValue(Integer.toString(row.min));
                maxField.setValue(Integer.toString(row.max));
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (drops.size() > visibleRows) {
            scroll = Math.max(0, Math.min(drops.size() - visibleRows, scroll + (scrollY < 0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private String clip(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (font.width(out.toString() + text.charAt(i)) > maxWidth - font.width("...")) {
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

    private record DropRow(int poolIndex, int index, String item, int weight, int min, int max,
                           boolean complex, String kind) {
        private ItemStack stack() {
            Identifier id = Identifier.tryParse(item);
            return id == null ? ItemStack.EMPTY
                    : BuiltInRegistries.ITEM.getOptional(id).map(ItemStack::new).orElse(ItemStack.EMPTY);
        }

        private String label() {
            if (complex) return "复杂条目";
            Identifier id = Identifier.tryParse(item);
            if (id == null) return item;
            return BuiltInRegistries.ITEM.getOptional(id)
                    .map(item -> new ItemStack(item).getHoverName().getString())
                    .orElse(item);
        }
    }
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 1.20.2+ Screen.render paints a background automatically. This screen keeps the
        // 1.20.1 reference ordering (background first, content, then widgets) and thus
        // suppresses the automatic background here.
        graphics.fill(left - 1, top - 1, left + panelW + 1, top + panelH + 1, PANEL_BORDER);
        graphics.fill(left, top, left + panelW, top + panelH, PANEL_BG);
        if (preview != null) {
            int modelScale = previewScale(preview, 24);
            preview.tickCount = 0;
            preview.setDeltaMovement(0, 0, 0);
            preview.setYRot(0);
            preview.setXRot(0);
            preview.yHeadRot = 0;
            preview.yBodyRot = 0;
            preview.walkAnimation.setSpeed(0);
            graphics.enableScissor(left + 4, top + 42, left + 92, top + 140);
            try {
                InventoryScreen.extractEntityInInventoryFollowsMouse(
                        graphics, left + 4, top + 42, left + 92, top + 140, modelScale,
                        0.0F, (float) mouseX, (float) mouseY, preview);
            } catch (RuntimeException ignored) {
                // Animated/block renderers may require a live level; skip preview only.
            } finally {
                graphics.disableScissor();
            }
        }

    }
}
