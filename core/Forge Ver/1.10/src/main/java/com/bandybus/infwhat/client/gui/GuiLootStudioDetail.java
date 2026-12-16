package com.bandybus.infwhat.client.gui;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.network.ModNetworking;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.inventory.GuiInventory;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Loot Studio drop details: entity preview, first-pool entries, and item/weight/min/max editor. */
public class GuiLootStudioDetail extends GuiScreen {

    private static final int VISIBLE_DROPS = 5;

    private final String entityName;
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
    private int panelW;
    private int panelH;
    private int panelLeft;
    private int panelTop;
    private boolean requested;
    private String displayName;

    public GuiLootStudioDetail(String entityName, ResourceLocation tableId) {
        this.entityName = entityName == null ? "" : entityName;
        this.tableId = tableId;
        this.displayName = this.entityName;
    }

    @Override
    public void initGui() {
        super.initGui();
        String oldItem = itemField == null ? "minecraft:diamond" : itemField.getText();
        String oldWeight = weightField == null ? "1" : weightField.getText();
        String oldMin = minField == null ? "1" : minField.getText();
        String oldMax = maxField == null ? "1" : maxField.getText();
        panelW = Math.min(260, width - 8);
        panelH = Math.max(140, height - 8);
        panelLeft = (width - panelW) / 2;
        panelTop = (height - panelH) / 2;
        preview = LootStudioClient.createPreview(entityName);
        displayName = LootStudioService.entityDisplayName(entityName);
        int left = panelLeft;
        int top = panelTop;
        int fieldY = top + panelH - 48;
        int buttonY = top + panelH - 26;
        itemField = field(left + 4, fieldY, 76);
        itemField.setText(oldItem);
        weightField = field(left + 84, fieldY, 26);
        weightField.setText(oldWeight);
        minField = field(left + 112, fieldY, 26);
        minField.setText(oldMin);
        maxField = field(left + 140, fieldY, 26);
        maxField.setText(oldMax);
        buttonList.add(new GuiButton(1, left + panelW - 82, fieldY, 78, 20, "Add"));
        buttonList.add(new GuiButton(2, left + 4, buttonY, 38, 20, "Save"));
        buttonList.add(new GuiButton(3, left + 44, buttonY, 38, 20, "Del"));
        buttonList.add(new GuiButton(4, left + 84, buttonY, 42, 20, "JSON"));
        buttonList.add(new GuiButton(5, left + 128, buttonY, 54, 20, "Complex"));
        buttonList.add(new GuiButton(6, left + 184, buttonY, 50, 20, "Back"));
        if (!requested) {
            requested = true;
            ModNetworking.sendLootStudioAction("read", entityName, "", "", 0, 1, 1, 1);
        }
    }

    private GuiTextField field(int x, int y, int width) {
        GuiTextField field = new GuiTextField(0, GuiCompat.font(), x, y, width, 18);
        field.setMaxStringLength(64);
        field.setEnableBackgroundDrawing(false);
        field.setTextColor(0xFFF0F5F7);
        return field;
    }

    /** Called by the client network bridge when a fresh table JSON arrives. */
    public void acceptData(String table, String json) {
        if (!tableId.toString().equals(table)) {
            return;
        }
        rawJson = json == null ? "{}" : json;
        drops.clear();
        try {
            JsonElement parsed = new JsonParser().parse(rawJson);
            if (!parsed.isJsonObject()) {
                status = "Invalid loot table";
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            for (int p = 0; p < pools.size(); p++) {
                JsonElement poolElement = pools.get(p);
                if (!poolElement.isJsonObject()) {
                    continue;
                }
                JsonObject pool = poolElement.getAsJsonObject();
                JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                        ? pool.getAsJsonArray("entries") : new JsonArray();
                for (int i = 0; i < entries.size(); i++) {
                    JsonElement element = entries.get(i);
                    String label = "complex";
                    boolean simple = false;
                    if (element.isJsonObject()) {
                        JsonObject entry = element.getAsJsonObject();
                        String type = entry.has("type") ? entry.get("type").getAsString() : "";
                        boolean itemType = "item".equals(type) || "minecraft:item".equals(type);
                        if (itemType && entry.has("name")) {
                            label = entry.get("name").getAsString();
                            simple = true;
                        }
                    }
                    drops.add(new DropRow(p, i, label, simple));
                }
            }
            status = drops.isEmpty() ? "No drops." : drops.size() + " drop(s)";
            if (selected < 0 || selected >= drops.size() || !drops.get(selected).editable()) {
                selected = firstEditable();
            }
        } catch (RuntimeException error) {
            status = "Invalid loot table";
        }
    }

    private int firstEditable() {
        for (int i = 0; i < drops.size(); i++) {
            if (drops.get(i).editable()) {
                return i;
            }
        }
        return drops.isEmpty() ? -1 : 0;
    }

    private DropRow selectedRow() {
        return selected >= 0 && selected < drops.size() ? drops.get(selected) : null;
    }

    private void openJsonEditor(boolean complexForm) {
        mc.displayGuiScreen(new GuiLootStudioJsonEditor(entityName, tableId, rawJson, complexForm));
    }

    private static Integer parseIntField(GuiTextField field, int fallback) {
        if (field == null) {
            return fallback;
        }
        String text = field.getText().trim();
        if (text.isEmpty()) {
            return fallback;
        }
        try {
            return Integer.valueOf(Integer.parseInt(text));
        } catch (NumberFormatException error) {
            return null;
        }
    }

    private void addDrop() {
        Integer weight = parseIntField(weightField, 1);
        Integer min = parseIntField(minField, 1);
        Integer max = parseIntField(maxField, 1);
        if (weight == null || min == null || max == null) {
            status = "Invalid number";
            return;
        }
        String item = itemField == null ? "" : itemField.getText().trim();
        ModNetworking.sendLootStudioAction("add", entityName, item, "", 0,
                weight, min, max);
        status = "Adding...";
    }

    private void saveDrop() {
        DropRow row = selectedRow();
        if (row == null || !row.editable()) {
            status = "Select an editable item row first";
            return;
        }
        Integer weight = parseIntField(weightField, 1);
        Integer min = parseIntField(minField, 1);
        Integer max = parseIntField(maxField, 1);
        if (weight == null || min == null || max == null) {
            status = "Invalid number";
            return;
        }
        String item = itemField == null ? "" : itemField.getText().trim();
        ModNetworking.sendLootStudioAction("update", entityName, item, "", row.entry,
                weight, min, max);
        status = "Saving...";
    }

    private void deleteDrop() {
        DropRow row = selectedRow();
        if (row == null) {
            status = "Select a drop first";
            return;
        }
        if (row.pool != 0) {
            status = "Read-only row (pool p" + row.pool + "); edit it as JSON";
            return;
        }
        ModNetworking.sendLootStudioAction("delete", entityName, "", "", row.entry, 1, 1, 1);
        status = "Deleting...";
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
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int left = panelLeft;
        int top = panelTop;
        GuiCompat.rect(left, top, left + panelW, top + panelH, 0xE012171A);
        GuiCompat.text("Loot Studio · Drops", left + 8, top + 8, 0xFF7FD08A);
        GuiCompat.text(displayName == null ? entityName : displayName, left + 8, top + 24, 0xFFF0F5F7);
        GuiCompat.text(tableId == null ? "?" : tableId.toString(), left + 8, top + 35, 0xFF7A8A92);
        if (preview != null) {
            LootStudioEntityRenderer.drawClipped(left + 45, top + 105,
                    LootStudioEntityRenderer.previewScale(preview, 24),
                    (float) (left + 45) - mouseX, (float) (top + 105) - mouseY,
                    preview, left + 4, top + 42, 88, 98);
        }
        GuiCompat.text(status, left + 8, top + panelH - 66, 0xFF7A8A92);
        for (int i = 0; i < Math.min(drops.size(), VISIBLE_DROPS); i++) {
            int y = top + 54 + i * 12;
            if (i == selected) {
                GuiCompat.rect(left + 86, y - 2, left + 246, y + 9, 0x5533AA55);
            }
            DropRow row = drops.get(i);
            String label = "p" + row.pool + " " + (row.simple ? row.label : "complex");
            GuiCompat.text(GuiCompat.clip(label, 158), left + 88, y, row.editable() ? 0xFFF0F5F7 : 0xFF9AA6AD);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
        if (itemField != null) {
            itemField.drawTextBox();
        }
        if (weightField != null) {
            weightField.drawTextBox();
        }
        if (minField != null) {
            minField.drawTextBox();
        }
        if (maxField != null) {
            maxField.drawTextBox();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button == null) {
            return;
        }
        switch (button.id) {
            case 1:
                addDrop();
                break;
            case 2:
                saveDrop();
                break;
            case 3:
                deleteDrop();
                break;
            case 4:
                openJsonEditor(false);
                break;
            case 5:
                openJsonEditor(true);
                break;
            case 6:
                mc.displayGuiScreen(new GuiLootStudio());
                break;
            default:
                super.actionPerformed(button);
                break;
        }
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (itemField != null) {
            itemField.mouseClicked(mouseX, mouseY, mouseButton);
        }
        if (weightField != null) {
            weightField.mouseClicked(mouseX, mouseY, mouseButton);
        }
        if (minField != null) {
            minField.mouseClicked(mouseX, mouseY, mouseButton);
        }
        if (maxField != null) {
            maxField.mouseClicked(mouseX, mouseY, mouseButton);
        }
        if (mouseX >= panelLeft + 86 && mouseX <= panelLeft + 246) {
            for (int i = 0; i < Math.min(drops.size(), VISIBLE_DROPS); i++) {
                int y = panelTop + 54 + i * 12;
                if (mouseY >= y - 2 && mouseY <= y + 9) {
                    selected = i;
                    break;
                }
            }
        }
        super.mouseClicked(mouseX, mouseY, mouseButton);
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE) {
            mc.displayGuiScreen(new GuiLootStudio());
            return;
        }
        if ((itemField != null && itemField.isFocused())
                || (weightField != null && weightField.isFocused())
                || (minField != null && minField.isFocused())
                || (maxField != null && maxField.isFocused())) {
            if (keyCode == Keyboard.KEY_RETURN || keyCode == Keyboard.KEY_NUMPADENTER) {
                return;
            }
            if (itemField != null && itemField.isFocused()) {
                itemField.textboxKeyTyped(typedChar, keyCode);
            } else if (weightField != null && weightField.isFocused()) {
                weightField.textboxKeyTyped(typedChar, keyCode);
            } else if (minField != null && minField.isFocused()) {
                minField.textboxKeyTyped(typedChar, keyCode);
            } else if (maxField != null && maxField.isFocused()) {
                maxField.textboxKeyTyped(typedChar, keyCode);
            }
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class DropRow {
        private final int pool;
        private final int entry;
        private final String label;
        private final boolean simple;

        private DropRow(int pool, int entry, String label, boolean simple) {
            this.pool = pool;
            this.entry = entry;
            this.label = label;
            this.simple = simple;
        }

        private boolean editable() {
            return simple && pool == 0;
        }
    }
}
