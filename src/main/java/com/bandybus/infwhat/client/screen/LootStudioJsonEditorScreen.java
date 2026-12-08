package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import com.bandybus.infwhat.client.screen.json.JsonTextBuffer;
import com.bandybus.infwhat.client.screen.json.JsonTokenizer;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.entity.EntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** VS Code style JSON editor for 1.16.5. */
public class LootStudioJsonEditorScreen extends Screen {
    private static final int ACTIVITY_W = 22;
    private static final int SIDEBAR_W = 110;
    private static final int TAB_H = 16;
    private static final int TOOL_H = 16;
    private static final int STATUS_H = 14;
    private static final int LINE_H = 9;

    private static final int BG = 0xFF1E1E1E;
    private static final int SIDEBAR_BG = 0xFF252526;
    private static final int ACTIVITY_BG = 0xFF333333;
    private static final int TAB_BG = 0xFF2D2D2D;
    private static final int STATUS_BG = 0xFF007ACC;
    private static final int TEXT = 0xFFD4D4D4;
    private static final int MUTED = 0xFF858585;
    private static final int KEY = 0xFF9CDCFE;
    private static final int STRING = 0xFFCE9178;
    private static final int NUMBER = 0xFFB5CEA8;
    private static final int LITERAL = 0xFF569CD6;
    private static final int PUNCT = 0xFFD4D4D4;
    private static final int ERROR = 0xFFF44747;
    private static final int CURRENT_LINE = 0xFF2A2D2E;

    private final EntityType<?> entityType;
    private final ResourceLocation tableId;
    private final JsonTextBuffer buffer;
    private JsonStructureNode structure;
    private int scrollLine;
    private int scrollColumn;
    private String status = "JSON";
    private boolean error;
    private View view = View.JSON;
    private final Map<JsonStructureNode, Integer> nodeRows = new IdentityHashMap<JsonStructureNode, Integer>();
    private JsonStructureNode selectedNode;

    private enum View {
        JSON, STRUCTURE, FORM
    }

    public LootStudioJsonEditorScreen(EntityType<?> entityType, ResourceLocation tableId, String json) {
        super(new StringTextComponent("Loot Studio · JSON"));
        this.entityType = entityType;
        this.tableId = tableId;
        this.buffer = new JsonTextBuffer(json == null || json.trim().isEmpty() ? "{}" : json);
        refreshStructure();
    }

    private void refreshStructure() {
        structure = JsonStructureNode.build(buffer.getText());
    }

    private int sidebarWidth() {
        return width >= 420 ? SIDEBAR_W : 0;
    }

    private int editorX() {
        return ACTIVITY_W + sidebarWidth();
    }

    private int toolX() {
        return editorX() + 4;
    }

    private int toolbarY() {
        return TAB_H + 2;
    }

    private int barY() {
        return TAB_H + TOOL_H;
    }

    private int textTop() {
        return TAB_H + TOOL_H + 4;
    }

    private void closeEditor() {
        Minecraft.getInstance().setScreen(new LootStudioDetailScreen(entityType, tableId));
    }

    private void save() {
        String json = buffer.getText();
        try {
            new JsonParser().parse(json);
        } catch (RuntimeException parseError) {
            status = "JSON 错误";
            error = true;
            return;
        }
        com.bandybus.infwhat.network.ModNetworking.sendLootStudioSaveJson(
                ForgeRegistries.ENTITIES.getKey(entityType).toString(), json);
        buffer.markSaved();
        status = "保存中...";
        error = false;
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(matrixStack);
        int sidebarW = sidebarWidth();
        int editorX = editorX();
        AbstractGui.fill(matrixStack, 0, 0, width, height, BG);
        AbstractGui.fill(matrixStack, 0, 0, ACTIVITY_W, height, ACTIVITY_BG);
        AbstractGui.fill(matrixStack, ACTIVITY_W, 0, ACTIVITY_W + sidebarW, height, SIDEBAR_BG);
        AbstractGui.fill(matrixStack, editorX, 0, width, TAB_H, TAB_BG);
        font.drawShadow(matrixStack, tableId.toString(), editorX + 4, 4, TEXT);
        drawActivityBar(matrixStack);
        if (sidebarW > 0 && view == View.JSON) {
            drawStructure(matrixStack, ACTIVITY_W + 4, TAB_H + 4);
        }

        if (view != View.JSON) {
            drawAlternateView(matrixStack, editorX);
            super.render(matrixStack, mouseX, mouseY, partialTick);
            return;
        }

        int textTop = textTop();
        int visibleLines = Math.max(1, (height - textTop - STATUS_H - 5) / LINE_H);
        if (buffer.getCursorLine() < scrollLine) {
            scrollLine = buffer.getCursorLine();
        } else if (buffer.getCursorLine() >= scrollLine + visibleLines) {
            scrollLine = buffer.getCursorLine() - visibleLines + 1;
        }

        int gutterW = font.width(String.valueOf(buffer.lineCount())) + 8;
        AbstractGui.fill(matrixStack, editorX, TAB_H, editorX + gutterW, height - STATUS_H, 0xFF1E1E1E);
        List<String> lines = buffer.getLines();
        for (int i = 0; i < visibleLines && scrollLine + i < lines.size(); i++) {
            int lineIndex = scrollLine + i;
            int y = textTop + i * LINE_H;
            if (lineIndex == buffer.getCursorLine()) {
                AbstractGui.fill(matrixStack, editorX + gutterW, y - 1, width, y + LINE_H - 1, CURRENT_LINE);
            }
            String number = String.valueOf(lineIndex + 1);
            font.drawShadow(matrixStack, number, editorX + gutterW - 3 - font.width(number), y, MUTED);
            drawLine(matrixStack, lines.get(lineIndex), editorX + gutterW + 3, y, lineIndex == buffer.getCursorLine());
        }

        drawHeader(matrixStack, toolX(), toolbarY(), 34, "SAVE");
        drawHeader(matrixStack, toolX() + 38, toolbarY(), 34, "BACK");
        AbstractGui.fill(matrixStack, editorX + gutterW, barY(), width - 4, barY() + 3, 0xFF3A3A3A);
        int maxCol = maxColumn();
        int barW = Math.max(20, width - editorX - gutterW - 4);
        int thumbW = Math.max(16, maxCol == 0 ? barW : barW * 32 / (maxCol + 32));
        int thumbX = editorX + gutterW + (maxCol == 0 ? 0 : (barW - thumbW) * scrollColumn / maxCol);
        AbstractGui.fill(matrixStack, thumbX, barY(), thumbX + thumbW, barY() + 3, 0xFF007ACC);

        int statusY = height - STATUS_H;
        AbstractGui.fill(matrixStack, 0, statusY, width, height, STATUS_BG);
        font.drawShadow(matrixStack, error ? "JSON 错误" : "JSON", 4, statusY + 3, 0xFFFFFFFF);
        font.drawShadow(matrixStack, "Ln " + (buffer.getCursorLine() + 1) + ", Col "
                + (buffer.getCursorColumn() + 1), 64, statusY + 3, 0xFFFFFFFF);
        font.drawShadow(matrixStack, status, width - 4 - font.width(status), statusY + 3, 0xFFFFFFFF);
        super.render(matrixStack, mouseX, mouseY, partialTick);
    }

    private void drawHeader(MatrixStack matrixStack, int x, int y, int w, String label) {
        AbstractGui.fill(matrixStack, x, y, x + w, y + 12, 0xFF3A3D41);
        font.drawShadow(matrixStack, label, x + (w - font.width(label)) / 2, y + 3, TEXT);
    }

    private void drawAlternateView(MatrixStack matrixStack, int editorX) {
        if (view == View.STRUCTURE) {
            drawStructure(matrixStack, editorX + 4, TAB_H + 6);
        } else {
            font.drawShadow(matrixStack, "FORM", editorX + 8, TAB_H + 10, 0xFF7FD08A);
            JsonObject entry = selectedEntry();
            if (selectedNode == null || entry == null) {
                font.drawShadow(matrixStack, "Select a simple item entry in Structure.",
                        editorX + 8, TAB_H + 26, MUTED);
            } else {
                String name = entry.has("name") ? entry.get("name").getAsString() : "?";
                font.drawShadow(matrixStack, "ITEM CARD", editorX + 8, TAB_H + 26, 0xFFFFFFFF);
                font.drawShadow(matrixStack, name, editorX + 8, TAB_H + 40, KEY);
                drawFieldCard(matrixStack, editorX + 8, TAB_H + 58, "WEIGHT", number(entry, "weight", 1));
                JsonObject count = countFunction(entry);
                drawFieldCard(matrixStack, editorX + 8, TAB_H + 82, "MIN", count == null ? 1 : number(count, "min", 1));
                drawFieldCard(matrixStack, editorX + 8, TAB_H + 106, "MAX", count == null ? 1 : number(count, "max", 1));
                font.drawShadow(matrixStack, "Click - / + to edit; saved as JSON.",
                        editorX + 8, TAB_H + 134, MUTED);
            }
        }
    }

    private void drawFieldCard(MatrixStack matrixStack, int x, int y, String label, int value) {
        AbstractGui.fill(matrixStack, x, y, x + 180, y + 20, 0xFF252526);
        AbstractGui.fill(matrixStack, x, y, x + 2, y + 20, 0xFF007ACC);
        font.drawShadow(matrixStack, label, x + 8, y + 6, MUTED);
        font.drawShadow(matrixStack, String.valueOf(value), x + 76, y + 6, TEXT);
        AbstractGui.fill(matrixStack, x + 112, y + 3, x + 128, y + 17, 0xFF3A3D41);
        font.drawShadow(matrixStack, "-", x + 119, y + 6, TEXT);
        AbstractGui.fill(matrixStack, x + 132, y + 3, x + 148, y + 17, 0xFF3A3D41);
        font.drawShadow(matrixStack, "+", x + 139, y + 6, TEXT);
    }

    private void drawActivityBar(MatrixStack matrixStack) {
        String[] labels = {"{}", "[]", "F", "<"};
        for (int i = 0; i < labels.length; i++) {
            int y = 6 + i * 20;
            boolean active = (i == 0 && view == View.JSON)
                    || (i == 1 && view == View.STRUCTURE)
                    || (i == 2 && view == View.FORM);
            if (active) {
                AbstractGui.fill(matrixStack, 0, y - 2, 2, y + 14, 0xFFFFFFFF);
            }
            font.drawShadow(matrixStack, clip(labels[i], ACTIVITY_W - 6), 4, y,
                    active ? 0xFFFFFFFF : 0xFF9A9A9A);
        }
    }

    private void drawStructure(MatrixStack matrixStack, int x, int y) {
        font.drawShadow(matrixStack, "STRUCTURE", x, y, MUTED);
        drawNode(matrixStack, structure, x, y + 11, 0);
    }

    private int drawNode(MatrixStack matrixStack, JsonStructureNode node, int x, int y, int depth) {
        if (y > height - STATUS_H - 10) {
            return y;
        }
        nodeRows.put(node, y);
        String prefix = node.children().isEmpty() ? "· " : (node.expanded() ? "▾ " : "▸ ");
        int maxWidth = Math.max(24, (view == View.STRUCTURE ? width - x - 12
                : editorX() - x - depth * 6 - 4));
        if (node == selectedNode) {
            AbstractGui.fill(matrixStack, x + depth * 6 - 2, y - 1, width, y + 8, 0x33264F78);
        }
        font.drawShadow(matrixStack, clip(prefix + node.label(), maxWidth),
                x + depth * 6, y, depth == 0 ? 0xFFFFFFFF : TEXT);
        int nextY = y + 9;
        if (node.expanded()) {
            for (JsonStructureNode child : node.children()) {
                nextY = drawNode(matrixStack, child, x, nextY, depth + 1);
            }
        }
        return nextY;
    }

    private void drawLine(MatrixStack matrixStack, String line, int x, int y, boolean current) {
        List<JsonTokenizer.Token> tokens = JsonTokenizer.tokenizeLine(line);
        int drawX = x - font.width(line.substring(0, Math.min(scrollColumn, line.length())));
        for (JsonTokenizer.Token token : tokens) {
            int start = Math.max(token.start(), scrollColumn);
            if (start >= token.end()) {
                continue;
            }
            String text = line.substring(start, token.end());
            font.drawShadow(matrixStack, text, drawX + font.width(line.substring(scrollColumn, start)), y,
                    color(token.type()));
        }
        if (current) {
            int cursorX = x + font.width(line.substring(0, Math.min(buffer.getCursorColumn(), line.length())))
                    - font.width(line.substring(0, Math.min(scrollColumn, line.length())));
            AbstractGui.fill(matrixStack, cursorX, y - 1, cursorX + 1, y + LINE_H - 1, 0xFFFFFFFF);
        }
    }

    private static int color(JsonTokenizer.Type type) {
        if (type == JsonTokenizer.Type.KEY) return KEY;
        if (type == JsonTokenizer.Type.STRING) return STRING;
        if (type == JsonTokenizer.Type.NUMBER) return NUMBER;
        if (type == JsonTokenizer.Type.LITERAL) return LITERAL;
        if (type == JsonTokenizer.Type.ERROR) return ERROR;
        return PUNCT;
    }

    public void testSetJson(String json) {
        buffer.setText(json);
        refreshStructure();
    }

    public void testSave() {
        save();
    }

    public void testSelectFirstEntryForm() {
        selectedNode = findEntryNode(structure);
        view = View.FORM;
    }

    public void testAdjust(String field, int delta) {
        adjust(field, delta);
    }

    private JsonStructureNode findEntryNode(JsonStructureNode node) {
        if (node.path().matches(".*\\.entries\\[\\d+\\]$")) {
            return node;
        }
        for (JsonStructureNode child : node.children()) {
            JsonStructureNode found = findEntryNode(child);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private JsonObject selectedEntry() {
        if (selectedNode == null) {
            return null;
        }
        try {
            JsonElement element = elementAt(new JsonParser().parse(buffer.getText()), entryPath());
            return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException error) {
            return null;
        }
    }

    private String entryPath() {
        String path = selectedNode.path();
        int cut = path.indexOf(".functions[");
        if (cut >= 0) {
            path = path.substring(0, cut);
        }
        cut = path.indexOf(".conditions[");
        if (cut >= 0) {
            path = path.substring(0, cut);
        }
        while (path.endsWith(".type") || path.endsWith(".name") || path.endsWith(".weight")) {
            path = path.substring(0, path.lastIndexOf('.'));
        }
        return path;
    }

    private static JsonElement elementAt(JsonElement root, String path) {
        JsonElement current = root;
        String clean = path.startsWith("$.") ? path.substring(2) : path;
        for (String segment : clean.split("\\.")) {
            if (segment.isEmpty()) {
                continue;
            }
            String key = segment;
            int index = -1;
            int bracket = segment.indexOf('[');
            if (bracket >= 0) {
                key = segment.substring(0, bracket);
                index = Integer.parseInt(segment.substring(bracket + 1, segment.length() - 1));
            }
            if (!current.isJsonObject()) {
                return null;
            }
            current = current.getAsJsonObject().get(key);
            if (current == null) {
                return null;
            }
            if (index >= 0) {
                if (!current.isJsonArray()) {
                    return null;
                }
                JsonArray array = current.getAsJsonArray();
                if (index >= array.size()) {
                    return null;
                }
                current = array.get(index);
            }
        }
        return current;
    }

    private static int number(JsonObject object, String key, int fallback) {
        return object != null && object.has(key) ? object.get(key).getAsInt() : fallback;
    }

    private static JsonObject countFunction(JsonObject entry) {
        if (entry == null || !entry.has("functions") || !entry.get("functions").isJsonArray()) {
            return null;
        }
        for (JsonElement element : entry.getAsJsonArray("functions")) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject function = element.getAsJsonObject();
            if (function.has("function") && "minecraft:set_count".equals(function.get("function").getAsString())) {
                return function.has("count") && function.get("count").isJsonObject()
                        ? function.getAsJsonObject("count") : function;
            }
        }
        return null;
    }

    private void adjust(String field, int delta) {
        JsonElement root = new JsonParser().parse(buffer.getText());
        JsonElement element = elementAt(root, entryPath());
        JsonObject entry = element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
        if (entry == null) {
            return;
        }
        if ("weight".equals(field)) {
            entry.addProperty("weight", Math.max(1, number(entry, "weight", 1) + delta));
        } else {
            JsonObject count = countFunction(entry);
            if (count == null) {
                JsonObject function = new JsonObject();
                function.addProperty("function", "minecraft:set_count");
                count = new JsonObject();
                count.addProperty("min", 1);
                count.addProperty("max", 1);
                function.add("count", count);
                JsonArray functions = entry.has("functions") && entry.get("functions").isJsonArray()
                        ? entry.getAsJsonArray("functions") : new JsonArray();
                functions.add(function);
                entry.add("functions", functions);
            }
            count.addProperty(field, Math.max(0, number(count, field, 1) + delta));
        }
        buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
        refreshStructure();
        status = "Form updated " + field;
    }

    private void jumpToNode(JsonStructureNode node) {
        String label = node.label();
        String needle = label;
        if (label.startsWith("type: ")) {
            needle = "\"type\": \"" + label.substring(6);
        } else if (label.startsWith("name: ")) {
            needle = "\"name\": \"" + label.substring(6);
        } else if (label.startsWith("function: ")) {
            needle = "\"function\": \"" + label.substring(10);
        } else if (label.startsWith("condition: ")) {
            needle = "\"condition\": \"" + label.substring(11);
        } else if (label.startsWith("pools[")) {
            needle = "\"pools\"";
        } else if (label.startsWith("entries[")) {
            needle = "\"entries\"";
        } else if (label.startsWith("children[")) {
            needle = "\"children\"";
        }
        List<String> lines = buffer.getLines();
        for (int i = 0; i < lines.size(); i++) {
            int at = lines.get(i).indexOf(needle);
            if (at >= 0) {
                if (view == View.JSON) {
                    buffer.setCursor(i, at);
                    scrollLine = Math.max(0, i - 2);
                    status = "Jumped to line " + (i + 1);
                } else {
                    status = "Selected line " + (i + 1);
                }
                return;
            }
        }
        status = "No JSON line for " + label;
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

    private int maxColumn() {
        int max = 0;
        for (String line : buffer.getLines()) {
            max = Math.max(max, line.length());
        }
        return max;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            closeEditor();
            return true;
        }
        if ((modifiers & 2) != 0 && keyCode == 83) {
            save();
            return true;
        }
        switch (keyCode) {
            case 257:
            case 335:
                buffer.newline();
                break;
            case 259:
                buffer.backspace();
                break;
            case 261:
                buffer.delete();
                break;
            case 263:
                buffer.moveLeft();
                break;
            case 262:
                buffer.moveRight();
                break;
            case 265:
                buffer.moveUp();
                break;
            case 264:
                buffer.moveDown();
                break;
            case 268:
                buffer.home();
                break;
            case 269:
                buffer.end();
                break;
            case 258:
                buffer.insert("  ");
                break;
            default:
                return super.keyPressed(keyCode, scanCode, modifiers);
        }
        refreshStructure();
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (codePoint >= 32 && codePoint != 127) {
            buffer.insert(String.valueOf(codePoint));
            refreshStructure();
            return true;
        }
        return super.charTyped(codePoint, modifiers);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            if (mouseY >= 4 && mouseY < 26) {
                view = View.JSON;
            } else if (mouseY >= 26 && mouseY < 48) {
                view = View.STRUCTURE;
            } else if (mouseY >= 48 && mouseY < 70) {
                view = View.FORM;
            } else if (mouseY >= 70 && mouseY < 90) {
                closeEditor();
            }
            return true;
        }
        if ((sidebarWidth() > 0 && mouseX >= ACTIVITY_W && mouseX < ACTIVITY_W + sidebarWidth())
                || (view == View.STRUCTURE && mouseX >= editorX())) {
            for (Map.Entry<JsonStructureNode, Integer> entry : nodeRows.entrySet()) {
                if (mouseY >= entry.getValue() - 2 && mouseY <= entry.getValue() + 7) {
                    JsonStructureNode node = entry.getKey();
                    selectedNode = node;
                    if (!node.children().isEmpty()) {
                        node.toggle();
                    } else {
                        jumpToNode(node);
                    }
                    return true;
                }
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 58 && mouseY <= TAB_H + 126) {
            String[] fields = {"weight", "min", "max"};
            int card = (int) ((mouseY - (TAB_H + 58)) / 24);
            if (card >= 0 && card < fields.length) {
                double relative = mouseX - (editorX() + 8);
                if (relative >= 112 && relative <= 128) {
                    adjust(fields[card], -1);
                    return true;
                }
                if (relative >= 132 && relative <= 148) {
                    adjust(fields[card], 1);
                    return true;
                }
            }
        }
        if (mouseY >= toolbarY() && mouseY <= toolbarY() + 12) {
            if (mouseX >= toolX() && mouseX <= toolX() + 34) {
                save();
                return true;
            }
            if (mouseX >= toolX() + 38 && mouseX <= toolX() + 72) {
                closeEditor();
                return true;
            }
        }
        int sidebarW = sidebarWidth();
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            if (mouseY >= 70 && mouseY < 90) {
                closeEditor();
            }
            return true;
        }
        if (sidebarW > 0 && mouseX < ACTIVITY_W + sidebarW) {
            return true;
        }
        int gutterW = font.width(String.valueOf(buffer.lineCount())) + 8;
        int line = (int) ((mouseY - textTop()) / LINE_H) + scrollLine;
        if (line < 0 || line >= buffer.lineCount()) {
            return true;
        }
        int targetX = (int) mouseX - editorX() - gutterW - 3;
        int column = 0;
        String text = buffer.line(line);
        while (column < text.length() && font.width(text.substring(0, column + 1)) <= targetX) {
            column++;
        }
        buffer.setCursor(line, column);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                scrollLine - (int) Math.signum(delta) * 3));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
