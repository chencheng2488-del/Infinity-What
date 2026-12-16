package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.LootStudioClient;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.network.LootStudioNetworking;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;

import java.util.ArrayList;
import java.util.List;

/**
 * Loot Studio drops editor for 1.7.10: edit simple item entries of the first pool, open the JSON
 * editor, or clear/reset the override.
 */
public class LootStudioDetailScreen extends GuiScreen {

    private static final int ROWS = 8;
    private static final int ROW_H = 12;
    private static final int PANEL_W = 330;
    private static final int PANEL_H = 208;

    private final String entity;
    private final String table;
    private final List<Drop> drops = new ArrayList<Drop>();
    private GuiTextField itemField;
    private GuiTextField weightField;
    private GuiTextField minField;
    private GuiTextField maxField;
    private String status = "Loading...";
    private String rawJson = "{}";
    private int selected = -1;
    private int panelLeft;
    private int panelTop;

    public LootStudioDetailScreen(String entity) {
        this.entity = entity;
        this.table = LootStudioService.defaultLootTable(entity);
    }

    @Override
    public void initGui() {
        panelLeft = (width - PANEL_W) / 2;
        panelTop = (height - PANEL_H) / 2;
        int fieldY = panelTop + PANEL_H - 52;
        int buttonY = panelTop + PANEL_H - 26;
        itemField = new GuiTextField(fontRenderer, panelLeft + 8, fieldY, 118, 16);
        itemField.setMaxStringLength(128);
        itemField.setText("minecraft:diamond");
        weightField = new GuiTextField(fontRenderer, panelLeft + 130, fieldY, 26, 16);
        weightField.setMaxStringLength(4);
        weightField.setText("1");
        minField = new GuiTextField(fontRenderer, panelLeft + 160, fieldY, 26, 16);
        minField.setMaxStringLength(3);
        minField.setText("1");
        maxField = new GuiTextField(fontRenderer, panelLeft + 190, fieldY, 26, 16);
        maxField.setMaxStringLength(3);
        maxField.setText("1");

        buttonList.add(new GuiButton(0, panelLeft + 220, fieldY - 2, 46, 18, "Add"));
        buttonList.add(new GuiButton(1, panelLeft + 270, fieldY - 2, 52, 18, "JSON"));
        buttonList.add(new GuiButton(2, panelLeft + 8, buttonY, 42, 18, "Save"));
        buttonList.add(new GuiButton(3, panelLeft + 52, buttonY, 38, 18, "Del"));
        buttonList.add(new GuiButton(4, panelLeft + 92, buttonY, 46, 18, "Clear"));
        buttonList.add(new GuiButton(5, panelLeft + 140, buttonY, 46, 18, "Reset"));
        buttonList.add(new GuiButton(6, panelLeft + 188, buttonY, 54, 18, "Reload"));
        buttonList.add(new GuiButton(7, panelLeft + 244, buttonY, 78, 18, "Back"));

        if (table != null) {
            LootStudioNetworking.sendLootStudioAction("read", entity, "", "", 0, 1, 1, 1);
        } else {
            status = "Unknown entity";
        }
    }

    /** Applies table JSON sent by the server. */
    public void acceptData(String incomingTable, String json) {
        if (table == null || incomingTable == null || !table.equals(incomingTable)) {
            return;
        }
        rawJson = json == null ? "{}" : json;
        drops.clear();
        try {
            JsonElement parsed = new JsonParser().parse(rawJson);
            if (!parsed.isJsonObject()) {
                throw new IllegalArgumentException("not an object");
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            if (pools.size() > 0 && pools.get(0).isJsonObject()) {
                JsonArray entries = pools.get(0).getAsJsonObject().has("entries")
                        ? pools.get(0).getAsJsonObject().getAsJsonArray("entries") : null;
                if (entries != null) {
                    for (int i = 0; i < entries.size() && i < 128; i++) {
                        JsonElement element = entries.get(i);
                        if (!element.isJsonObject()) {
                            continue;
                        }
                        JsonObject entry = element.getAsJsonObject();
                        Drop drop = new Drop();
                        drop.index = i;
                        String type = entry.has("type") ? entry.get("type").getAsString() : "";
                        boolean simple = "minecraft:item".equals(type) && entry.has("name");
                        drop.simple = simple;
                        drop.label = simple ? entry.get("name").getAsString() : "(complex)";
                        drop.item = simple ? entry.get("name").getAsString() : "";
                        drop.weight = entry.has("weight") ? entry.get("weight").getAsInt() : 1;
                        drop.min = 1;
                        drop.max = 1;
                        if (simple && entry.has("functions") && entry.get("functions").isJsonArray()) {
                            JsonArray functions = entry.getAsJsonArray("functions");
                            for (int f = 0; f < functions.size(); f++) {
                                JsonElement functionElement = functions.get(f);
                                if (!functionElement.isJsonObject()) {
                                    continue;
                                }
                                JsonObject function = functionElement.getAsJsonObject();
                                if (!function.has("function")
                                        || !"minecraft:set_count".equals(function.get("function").getAsString())
                                        || !function.has("count")) {
                                    continue;
                                }
                                JsonElement count = function.get("count");
                                if (count.isJsonObject()) {
                                    JsonObject range = count.getAsJsonObject();
                                    drop.min = range.has("min") ? range.get("min").getAsInt() : 1;
                                    drop.max = range.has("max") ? range.get("max").getAsInt() : drop.min;
                                }
                            }
                        }
                        drops.add(drop);
                    }
                }
            }
            status = drops.isEmpty() ? "No drops." : drops.size() + " drop(s)";
        } catch (RuntimeException error) {
            status = "Invalid loot table";
        }
        selected = -1;
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        String[] pending = LootStudioClient.takePending();
        if (pending != null) {
            acceptData(pending[0], pending[1]);
        }
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(panelLeft, panelTop, panelLeft + PANEL_W, panelTop + PANEL_H, 0xE012171A);
        drawRect(panelLeft, panelTop, panelLeft + PANEL_W, panelTop + 1, 0xFF070B0E);
        drawRect(panelLeft, panelTop + PANEL_H - 1, panelLeft + PANEL_W, panelTop + PANEL_H,
                0xFF070B0E);
        fontRenderer.drawStringWithShadow("Loot Studio - Drops", panelLeft + 8,
                panelTop + 7, 0xFF7FD08A);
        fontRenderer.drawString(entity + (table == null ? "" : "  ->  " + table),
                panelLeft + 8, panelTop + 20, 0xFFF0F5F7);
        fontRenderer.drawString("item id / weight / min / max", panelLeft + 8,
                panelTop + PANEL_H - 64, 0xFF7A8A92);
        fontRenderer.drawString(status, panelLeft + 8, panelTop + PANEL_H - 74,
                0xFF7A8A92);
        for (int i = 0; i < Math.min(drops.size(), ROWS); i++) {
            int y = panelTop + 36 + i * ROW_H;
            if (i == selected) {
                drawRect(panelLeft + 6, y - 1, panelLeft + PANEL_W - 6, y + ROW_H - 1,
                        0x55306A45);
            }
            Drop drop = drops.get(i);
            String label = drop.index + ": " + clip(drop.label, 230) + "  x1 w" + drop.weight
                    + " " + drop.min + ".." + drop.max;
            fontRenderer.drawString(label, panelLeft + 8, y,
                    drop.simple ? 0xFFF0F5F7 : 0xFFB0A060);
        }
        if (itemField != null) {
            itemField.drawTextBox();
            weightField.drawTextBox();
            minField.drawTextBox();
            maxField.drawTextBox();
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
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
    protected void actionPerformed(GuiButton button) {
        switch (button.id) {
            case 0:
                addDrop();
                break;
            case 1:
                mc.displayGuiScreen(new LootStudioJsonEditorScreen(this, entity, rawJson));
                break;
            case 2:
                updateDrop();
                break;
            case 3:
                deleteDrop();
                break;
            case 4:
                LootStudioNetworking.sendLootStudioAction("clear", entity, "", "", 0, 1, 1, 1);
                status = "Clearing...";
                break;
            case 5:
                LootStudioNetworking.sendLootStudioAction("reset", entity, "", "", 0, 1, 1, 1);
                status = "Resetting...";
                break;
            case 6:
                LootStudioNetworking.sendLootStudioAction("reload", entity, "", "", 0, 1, 1, 1);
                status = "Reload requested";
                break;
            case 7:
                mc.displayGuiScreen(new LootStudioScreen());
                break;
            default:
                break;
        }
    }

    private void addDrop() {
        try {
            String item = itemField.getText().trim();
            if (item.isEmpty()) {
                throw new IllegalArgumentException("item id is empty");
            }
            int weight = parseInt(weightField.getText(), "weight", 1, 1000);
            int min = parseInt(minField.getText(), "min", 1, 64);
            int max = parseInt(maxField.getText(), "max", 1, 64);
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
            LootStudioNetworking.sendLootStudioAction("add", entity, item, "", 0, weight, min, max);
            status = "Adding...";
        } catch (RuntimeException error) {
            status = "Error: " + error.getMessage();
        }
    }

    private void updateDrop() {
        try {
            if (selected < 0 || selected >= drops.size()) {
                throw new IllegalArgumentException("select a drop row first");
            }
            String item = itemField.getText().trim();
            if (item.isEmpty()) {
                throw new IllegalArgumentException("item id is empty");
            }
            int weight = parseInt(weightField.getText(), "weight", 1, 1000);
            int min = parseInt(minField.getText(), "min", 1, 64);
            int max = parseInt(maxField.getText(), "max", 1, 64);
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
            LootStudioNetworking.sendLootStudioAction("update", entity, item, "", drops.get(selected).index,
                    weight, min, max);
            status = "Saving...";
        } catch (RuntimeException error) {
            status = "Error: " + error.getMessage();
        }
    }

    private void deleteDrop() {
        if (selected < 0 || selected >= drops.size()) {
            status = "Select a drop row first";
            return;
        }
        LootStudioNetworking.sendLootStudioAction("delete", entity, "", "", drops.get(selected).index,
                1, 1, 1);
        status = "Deleting...";
    }

    private static int parseInt(String raw, String label, int min, int max) {
        int value;
        try {
            value = Integer.parseInt(raw.trim());
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(label + " must be an integer");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException(label + " must be " + min + ".." + max);
        }
        return value;
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        super.mouseClicked(mouseX, mouseY, button);
        if (itemField == null) {
            return;
        }
        // 1.6.4 GuiTextField keeps xPos/yPos/width/height private, so the hit test uses the
        // same layout constants as initGui instead of reading them back from the widget.
        int fieldY = panelTop + PANEL_H - 52;
        int[] fieldX = {panelLeft + 8, panelLeft + 130, panelLeft + 160, panelLeft + 190};
        int[] fieldW = {118, 26, 26, 26};
        GuiTextField[] fields = new GuiTextField[]{itemField, weightField, minField, maxField};
        boolean clickedField = false;
        for (int i = 0; i < fields.length; i++) {
            GuiTextField field = fields[i];
            boolean inside = mouseX >= fieldX[i] && mouseX < fieldX[i] + fieldW[i]
                    && mouseY >= fieldY && mouseY < fieldY + 16;
            if (inside) {
                field.mouseClicked(mouseX, mouseY, button);
                field.setFocused(true);
                clickedField = true;
            } else {
                field.setFocused(false);
            }
        }
        if (clickedField) {
            return;
        }
        int row = (mouseY - (panelTop + 36)) / ROW_H;
        if (row >= 0 && row < Math.min(drops.size(), ROWS) && mouseX >= panelLeft + 4
                && mouseX < panelLeft + PANEL_W - 4) {
            selected = row;
            Drop drop = drops.get(row);
            if (drop.simple) {
                itemField.setText(drop.item);
                weightField.setText(Integer.toString(drop.weight));
                minField.setText(Integer.toString(drop.min));
                maxField.setText(Integer.toString(drop.max));
                status = "Selected drop " + drop.index;
            } else {
                status = "Complex entry: delete it or use JSON";
            }
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            mc.displayGuiScreen(new LootStudioScreen());
            return;
        }
        if (itemField != null) {
            GuiTextField[] fields = new GuiTextField[]{itemField, weightField, minField, maxField};
            for (GuiTextField field : fields) {
                if (field.isFocused() && field.textboxKeyTyped(typedChar, keyCode)) {
                    return;
                }
            }
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class Drop {
        private int index;
        private String label;
        private boolean simple;
        private String item;
        private int weight;
        private int min;
        private int max;
    }
}
