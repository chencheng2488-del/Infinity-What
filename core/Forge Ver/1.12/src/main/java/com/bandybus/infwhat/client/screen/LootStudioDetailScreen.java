package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.network.ModNetworking;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Drop editor for one entity: preview on the left, drop list and CRUD fields on the right. */
@SideOnly(Side.CLIENT)
public class LootStudioDetailScreen extends GuiScreen {
    private static final int ROW_H = 12;
    private static final int VISIBLE = 3;
    private final ResourceLocation entityId;
    private final ResourceLocation tableId;
    private final List<DropRow> drops = new ArrayList<DropRow>();
    private EntityLivingBase preview;
    private GuiTextField itemField;
    private GuiTextField weightField;
    private GuiTextField minField;
    private GuiTextField maxField;
    private String status = "Loading...";
    private String rawJson = "{}";
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;
    private int scroll;
    private int panelW;
    private int panelH;
    private int panelLeft;
    private int panelTop;
    private static final int BUTTON_ADD = 1;
    private static final int BUTTON_SAVE = 2;
    private static final int BUTTON_DELETE = 3;
    private static final int BUTTON_JSON = 4;
    private static final int BUTTON_COMPLEX = 5;
    private static final int BUTTON_BACK = 6;

    public LootStudioDetailScreen(ResourceLocation entityId, ResourceLocation tableId) {
        this.entityId = entityId;
        this.tableId = tableId;
    }

    @Override
    public void initGui() {
        super.initGui();
        panelW = Math.min(260, width - 8);
        panelH = Math.max(120, height - 8);
        panelLeft = (width - panelW) / 2;
        panelTop = (height - panelH) / 2;
        World world = mc.world;
        if (world != null) {
            try {
                Entity entity = EntityList.newEntity(EntityList.getClass(entityId), world);
                if (entity instanceof EntityLivingBase) {
                    preview = (EntityLivingBase) entity;
                }
            } catch (RuntimeException ignored) {
                preview = null;
            }
        }
        int left = panelLeft;
        int top = panelTop;
        int fieldY = top + panelH - 48;
        int buttonY = top + panelH - 26;
        itemField = field(left + 4, fieldY, 76, "minecraft:diamond");
        weightField = field(left + 84, fieldY, 26, "1");
        minField = field(left + 112, fieldY, 26, "1");
        maxField = field(left + 140, fieldY, 26, "1");
        this.buttonList.clear();
        this.buttonList.add(new GuiButton(BUTTON_ADD, left + panelW - 82, fieldY, 78, 20, "Add"));
        this.buttonList.add(new GuiButton(BUTTON_SAVE, left + 4, buttonY, 38, 20, "Save"));
        this.buttonList.add(new GuiButton(BUTTON_DELETE, left + 44, buttonY, 38, 20, "Del"));
        this.buttonList.add(new GuiButton(BUTTON_JSON, left + 84, buttonY, 42, 20, "JSON"));
        this.buttonList.add(new GuiButton(BUTTON_COMPLEX, left + 128, buttonY, 54, 20, "Complex"));
        this.buttonList.add(new GuiButton(BUTTON_BACK, left + 184, buttonY, 50, 20, "Back"));
        if (mc.getConnection() != null) {
            com.bandybus.infwhat.network.ModNetworking.sendLootStudioAction("read", entityId.toString(), "", "", 0, 0, 0, 0);
        }
    }

    private GuiTextField field(int x, int y, int width, String value) {
        GuiTextField field = new GuiTextField(0, fontRenderer, x, y, width, 18);
        field.setMaxStringLength(128);
        field.setText(value);
        return field;
    }

    public void acceptData(String table, String json) {
        if (!this.tableId.toString().equals(table)) {
            return;
        }
        rawJson = json;
        drops.clear();
        selected = -1;
        scroll = 0;
        try {
            JsonElement parsed = new JsonParser().parse(json);
            if (!parsed.isJsonObject()) {
                status = "Invalid loot table";
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            for (int p = 0; p < pools.size(); p++) {
                if (!pools.get(p).isJsonObject()) {
                    continue;
                }
                JsonObject pool = pools.get(p).getAsJsonObject();
                JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                        ? pool.getAsJsonArray("entries") : new JsonArray();
                for (int i = 0; i < entries.size(); i++) {
                    drops.add(parseEntry(p, i, entries.get(i)));
                }
            }
            status = drops.isEmpty() ? "No drops." : drops.size() + " drop(s)";
        } catch (RuntimeException error) {
            status = "Invalid loot table";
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
                if (!function.isJsonObject()) {
                    continue;
                }
                JsonObject fn = function.getAsJsonObject();
                if (fn.has("function") && "minecraft:set_count".equals(fn.get("function").getAsString())
                        && fn.has("count") && fn.get("count").isJsonObject()) {
                    JsonObject count = fn.getAsJsonObject("count");
                    if (count.has("min")) {
                        min = count.get("min").getAsInt();
                    }
                    if (count.has("max")) {
                        max = count.get("max").getAsInt();
                    }
                }
            }
        }
        // 1.12 loot tables use the bare "item" entry type; accept the namespaced form too.
        boolean complex = !("item".equals(type) || "minecraft:item".equals(type)) || item.isEmpty();
        return new DropRow(poolIndex, index, item, weight, min, max, complex, type);
    }

    public void testAdd() {
        addDrop();
    }

    public void testSave() {
        saveDrop();
    }

    public void testDelete() {
        deleteDrop();
    }

    private void openJsonEditor(boolean complexForm) {
        mc.displayGuiScreen(new LootStudioJsonEditorScreen(entityId, tableId, rawJson, complexForm));
    }

    private void addDrop() {
        try {
            int weight = Integer.parseInt(weightField.getText().trim());
            int min = Integer.parseInt(minField.getText().trim());
            int max = Integer.parseInt(maxField.getText().trim());
            ModNetworking.sendLootStudioAction("add", entityId.toString(),
                    itemField.getText().trim(), "", -1, weight, min, max);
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
        if (row.poolIndex != 0) {
            status = "Only first-pool entries can be edited here; use JSON for other pools.";
            return;
        }
        if (row.complex) {
            status = "Complex entries are read-only in the GUI; use JSON.";
            return;
        }
        try {
            int weight = Integer.parseInt(weightField.getText().trim());
            int min = Integer.parseInt(minField.getText().trim());
            int max = Integer.parseInt(maxField.getText().trim());
            ModNetworking.sendLootStudioAction("update", entityId.toString(),
                    itemField.getText().trim(), "", row.index, weight, min, max);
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
            JsonElement parsed = new JsonParser().parse(rawJson);
            if (!parsed.isJsonObject()) {
                status = "Invalid loot table";
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            if (row.poolIndex >= pools.size() || !pools.get(row.poolIndex).isJsonObject()) {
                status = "Pool not found.";
                return;
            }
            JsonObject pool = pools.get(row.poolIndex).getAsJsonObject();
            JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                    ? pool.getAsJsonArray("entries") : new JsonArray();
            if (row.index >= entries.size()) {
                status = "Entry not found.";
                return;
            }
            entries.remove(row.index);
            rawJson = new GsonBuilder().setPrettyPrinting().create().toJson(root);
            ModNetworking.sendLootStudioSaveJson(entityId.toString(), rawJson);
            selected = -1;
            acceptData(tableId.toString(), rawJson);
            status = "Deleted entry " + row.index;
        } catch (RuntimeException error) {
            status = "Delete failed: " + error.getMessage();
        }
    }

    private int rowAt(int mouseX, int mouseY) {
        int first = Math.min(scroll, Math.max(0, drops.size() - VISIBLE));
        for (int i = first; i < Math.min(drops.size(), first + VISIBLE); i++) {
            int y = panelTop + 50 + (i - first) * ROW_H;
            if (mouseX >= panelLeft + 84 && mouseX < panelLeft + panelW - 8
                    && mouseY >= y && mouseY < y + ROW_H) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int left = panelLeft;
        int top = panelTop;
        Gui.drawRect(left, top, left + panelW, top + panelH, 0xE012171A);
        fontRenderer.drawString("Loot Studio · Drops", left + 8, top + 8, 0xFF7FD08A);
        fontRenderer.drawString(displayName(), left + 8, top + 24, 0xFFF0F5F7);
        fontRenderer.drawString(tableId.toString(), left + 8, top + 35, 0xFF7A8A92);
        if (preview != null) {
            try {
                GuiInventory.drawEntityOnScreen(left + 45, top + 105, 24,
                        (float) (left + 45) - mouseX, (float) (top + 105) - mouseY, preview);
            } catch (RuntimeException ignored) {
                // Skip animated/block renderers that need a live level.
            }
        }
        fontRenderer.drawString(status, left + 8, top + panelH - 66, 0xFF7A8A92);
        int first = Math.min(scroll, Math.max(0, drops.size() - VISIBLE));
        for (int i = first; i < Math.min(drops.size(), first + VISIBLE); i++) {
            int y = top + 50 + (i - first) * ROW_H;
            if (i == selected) {
                Gui.drawRect(left + 84, y - 1, left + panelW - 8, y + ROW_H - 1, 0xFF256B43);
            }
            DropRow row = drops.get(i);
            fontRenderer.drawString(clip(row.label(), 158), left + 88, y, 0xFFF0F5F7);
        }
        if (drops.size() > VISIBLE) {
            fontRenderer.drawString((first + 1) + "/" + drops.size(),
                    left + panelW - 34, top + 8, 0xFF7A8A92);
        }
        int fieldY = top + panelH - 48;
        fontRenderer.drawString("id", left + 4, fieldY - 9, 0xFF7A8A92);
        fontRenderer.drawString("w", left + 84, fieldY - 9, 0xFF7A8A92);
        fontRenderer.drawString("min", left + 112, fieldY - 9, 0xFF7A8A92);
        fontRenderer.drawString("max", left + 140, fieldY - 9, 0xFF7A8A92);
        super.drawScreen(mouseX, mouseY, partialTicks);
        drawField(itemField);
        drawField(weightField);
        drawField(minField);
        drawField(maxField);
    }

    private void drawField(GuiTextField field) {
        if (field != null) {
            field.drawTextBox();
        }
    }

    private String displayName() {
        if (preview != null && preview.getName() != null) {
            return preview.getName();
        }
        return entityId.toString();
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (itemField != null) {
            itemField.updateCursorCounter();
        }
        if (weightField != null) {
            weightField.updateCursorCounter();
        }
        if (minField != null) {
            minField.updateCursorCounter();
        }
        if (maxField != null) {
            maxField.updateCursorCounter();
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseButton == 0) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                long now = System.currentTimeMillis();
                boolean doubleClick = index == lastClick && now - lastClickTime <= 320L;
                lastClick = index;
                lastClickTime = now;
                selected = index;
                DropRow row = drops.get(index);
                if (doubleClick) {
                    openJsonEditor(row.complex);
                    return;
                }
                if (row.complex) {
                    status = "Complex entries are read-only in the GUI; double-click for JSON.";
                    return;
                }
                itemField.setText(row.item);
                weightField.setText(Integer.toString(row.weight));
                minField.setText(Integer.toString(row.min));
                maxField.setText(Integer.toString(row.max));
                return;
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
        if (itemField != null && itemField.mouseClicked(mouseX, mouseY, mouseButton)) {
            return;
        }
        if (weightField != null && weightField.mouseClicked(mouseX, mouseY, mouseButton)) {
            return;
        }
        if (minField != null && minField.mouseClicked(mouseX, mouseY, mouseButton)) {
            return;
        }
        if (maxField != null) {
            maxField.mouseClicked(mouseX, mouseY, mouseButton);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            super.keyTyped(typedChar, keyCode);
            return;
        }
        GuiTextField[] fields = {itemField, weightField, minField, maxField};
        for (GuiTextField field : fields) {
            if (field != null && field.isFocused() && field.textboxKeyTyped(typedChar, keyCode)) {
                return;
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        switch (button.id) {
            case BUTTON_ADD:
                addDrop();
                break;
            case BUTTON_SAVE:
                saveDrop();
                break;
            case BUTTON_DELETE:
                deleteDrop();
                break;
            case BUTTON_JSON:
                openJsonEditor(false);
                break;
            case BUTTON_COMPLEX:
                openJsonEditor(true);
                break;
            case BUTTON_BACK:
                mc.displayGuiScreen(new LootStudioScreen());
                break;
            default:
                super.actionPerformed(button);
                break;
        }
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0 && drops.size() > VISIBLE) {
            scroll = Math.max(0, Math.min(drops.size() - VISIBLE,
                    scroll + (wheel < 0 ? 1 : -1)));
        }
    }

    private String clip(String text, int maxWidth) {
        if (fontRenderer.getStringWidth(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (fontRenderer.getStringWidth(out.toString() + text.charAt(i))
                    > maxWidth - fontRenderer.getStringWidth("...")) {
                break;
            }
            out.append(text.charAt(i));
        }
        return out.append("...").toString();
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class DropRow {
        private final int poolIndex;
        private final int index;
        private final String item;
        private final int weight;
        private final int min;
        private final int max;
        private final boolean complex;
        private final String kind;

        private DropRow(int poolIndex, int index, String item, int weight, int min, int max,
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

        private String label() {
            if (complex) {
                return "p" + poolIndex + " complex " + shortKind(kind);
            }
            return "p" + poolIndex + " " + item + " w" + weight + " " + min + ".." + max;
        }

        private static String shortKind(String kind) {
            if (kind == null || kind.isEmpty()) {
                return "complex";
            }
            String value = kind.startsWith("minecraft:") ? kind.substring(10) : kind;
            return value.length() > 12 ? value.substring(0, 12) + "..." : value;
        }
    }
}
