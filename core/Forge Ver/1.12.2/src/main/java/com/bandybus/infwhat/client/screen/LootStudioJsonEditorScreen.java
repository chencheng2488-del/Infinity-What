package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.screen.json.JsonRepair;
import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import com.bandybus.infwhat.client.screen.json.JsonTextBuffer;
import com.bandybus.infwhat.client.screen.json.JsonTokenizer;
import com.bandybus.infwhat.network.ModNetworking;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** VS Code style JSON editor for Loot Studio (1.12 port of the 1.16.5 editor). */
@SideOnly(Side.CLIENT)
public class LootStudioJsonEditorScreen extends GuiScreen {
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

    private final ResourceLocation entityId;
    private final ResourceLocation tableId;
    private final JsonTextBuffer buffer;
    private JsonStructureNode structure;
    private int scrollLine;
    private int scrollColumn;
    private String status = "JSON";
    private boolean error;
    private int errorLine = -1;
    private int errorColumn = -1;
    private String repairSuggestion;
    private String repairSummary = "";
    private int complexChildCount = 1;
    private boolean complexTableChild;
    private int complexPoolIndex;
    private final Deque<String> undoStack = new ArrayDeque<String>();
    private final Deque<String> redoStack = new ArrayDeque<String>();
    private View view = View.JSON;
    private final Map<JsonStructureNode, Integer> nodeRows =
            new IdentityHashMap<JsonStructureNode, Integer>();
    private JsonStructureNode selectedNode;

    private enum View {
        JSON, STRUCTURE, FORM
    }

    public LootStudioJsonEditorScreen(ResourceLocation entityId, ResourceLocation tableId, String json) {
        this.entityId = entityId;
        this.tableId = tableId;
        this.buffer = new JsonTextBuffer(json == null || json.trim().isEmpty() ? "{}" : json);
        refreshStructure();
    }

    public LootStudioJsonEditorScreen(ResourceLocation entityId, ResourceLocation tableId,
                                      String json, boolean startForm) {
        this(entityId, tableId, json);
        if (startForm) {
            this.view = View.FORM;
        }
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

    private void locateError(Throwable throwable) {
        errorLine = -1;
        errorColumn = -1;
        Throwable current = throwable;
        while (current != null) {
            String message = current.getMessage();
            if (message != null) {
                java.util.regex.Matcher matcher = java.util.regex.Pattern
                        .compile("(?i)line\\s+(\\d+)(?:\\s*[,;:]?\\s*column\\s+(\\d+))?")
                        .matcher(message);
                if (matcher.find()) {
                    errorLine = Math.max(0, Integer.parseInt(matcher.group(1)) - 1);
                    if (matcher.group(2) != null) {
                        errorColumn = Math.max(0, Integer.parseInt(matcher.group(2)) - 1);
                    }
                    status = errorColumn >= 0
                            ? "JSON 错误 L" + (errorLine + 1) + ":C" + (errorColumn + 1)
                            : "JSON 错误 L" + (errorLine + 1);
                    if (errorLine >= buffer.lineCount()) {
                        errorLine = buffer.lineCount() - 1;
                    }
                    scrollLine = Math.max(0, errorLine - 2);
                    return;
                }
            }
            current = current.getCause();
        }
        status = "JSON 错误";
    }

    private void closeEditor() {
        mc.displayGuiScreen(new LootStudioDetailScreen(entityId, tableId));
    }

    private void applyRepair() {
        if (repairSuggestion == null) {
            status = error ? "没有可安全应用的修复" : "JSON 正常，无需修复";
            return;
        }
        buffer.setText(repairSuggestion);
        refreshStructure();
        repairSuggestion = null;
        repairSummary = "";
        errorLine = -1;
        errorColumn = -1;
        error = false;
        status = "已应用修复";
    }

    private void save() {
        String json = buffer.getText();
        try {
            new JsonParser().parse(json);
            errorLine = -1;
            errorColumn = -1;
            repairSuggestion = null;
            repairSummary = "";
        } catch (RuntimeException parseError) {
            locateError(parseError);
            repairSuggestion = null;
            repairSummary = "";
            JsonRepair.Result repair = JsonRepair.suggest(json);
            if (repair.changed()) {
                try {
                    new JsonParser().parse(repair.repaired());
                    repairSuggestion = repair.repaired();
                    repairSummary = String.join(", ", repair.issues());
                    status = status + " · 可修复";
                } catch (RuntimeException stillBroken) {
                    repairSummary = "无法安全修复";
                }
            }
            error = true;
            return;
        }
        ModNetworking.sendLootStudioSaveJson(entityId.toString(), json);
        buffer.markSaved();
        status = "保存中...";
        error = false;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        int sidebarW = sidebarWidth();
        int editorX = editorX();
        rect(0, 0, width, height, BG);
        rect(0, 0, ACTIVITY_W, height, ACTIVITY_BG);
        rect(ACTIVITY_W, 0, ACTIVITY_W + sidebarW, height, SIDEBAR_BG);
        rect(editorX, 0, width, TAB_H, TAB_BG);
        fontRenderer.drawStringWithShadow(tableId.toString(), editorX + 4, 4, TEXT);
        drawActivityBar();
        if (sidebarW > 0 && view == View.JSON) {
            drawStructure(ACTIVITY_W + 4, TAB_H + 4);
        }

        if (view != View.JSON) {
            drawAlternateView(editorX);
            return;
        }

        int textTop = textTop();
        int visibleLines = Math.max(1, (height - textTop - STATUS_H - 5) / LINE_H);
        // Do not snap scrollLine back to the cursor every frame; wheel scrolling
        // must be able to move away from the cursor.

        int gutterW = fontRenderer.getStringWidth(String.valueOf(buffer.lineCount())) + 8;
        rect(editorX, TAB_H, editorX + gutterW, height - STATUS_H, 0xFF1E1E1E);
        List<String> lines = buffer.getLines();
        for (int i = 0; i < visibleLines && scrollLine + i < lines.size(); i++) {
            int lineIndex = scrollLine + i;
            int y = textTop + i * LINE_H;
            if (lineIndex == errorLine) {
                rect(editorX + gutterW, y - 1, width, y + LINE_H - 1, 0x55F44747);
            }
            if (lineIndex == buffer.getCursorLine()) {
                rect(editorX + gutterW, y - 1, width, y + LINE_H - 1, CURRENT_LINE);
            }
            String number = String.valueOf(lineIndex + 1);
            fontRenderer.drawStringWithShadow(number,
                    editorX + gutterW - 3 - fontRenderer.getStringWidth(number), y, MUTED);
            drawLine(lines.get(lineIndex), editorX + gutterW + 3, y,
                    lineIndex == buffer.getCursorLine());
        }

        drawHeader(toolX(), toolbarY(), 34, "SAVE");
        drawHeader(toolX() + 38, toolbarY(), 34, "BACK");
        drawHeader(toolX() + 78, toolbarY(), 34, "FIX");
        rect(editorX + gutterW, barY(), width - 4, barY() + 3, 0xFF3A3A3A);
        int maxCol = maxColumn();
        int barW = Math.max(20, width - editorX - gutterW - 4);
        int thumbW = Math.max(16, maxCol == 0 ? barW : barW * 32 / (maxCol + 32));
        int thumbX = editorX + gutterW
                + (maxCol == 0 ? 0 : (barW - thumbW) * scrollColumn / maxCol);
        rect(thumbX, barY(), thumbX + thumbW, barY() + 3, 0xFF007ACC);

        int statusY = height - STATUS_H;
        rect(0, statusY, width, height, STATUS_BG);
        fontRenderer.drawStringWithShadow(error ? "JSON 错误" : "JSON", 4, statusY + 3, 0xFFFFFFFF);
        fontRenderer.drawStringWithShadow("Ln " + (buffer.getCursorLine() + 1) + ", Col "
                + (buffer.getCursorColumn() + 1), 64, statusY + 3, 0xFFFFFFFF);
        fontRenderer.drawStringWithShadow(status, width - 4 - fontRenderer.getStringWidth(status),
                statusY + 3, 0xFFFFFFFF);
    }

    private void rect(int x1, int y1, int x2, int y2, int color) {
        Gui.drawRect(x1, y1, x2, y2, color);
    }

    private void drawHeader(int x, int y, int w, String label) {
        rect(x, y, x + w, y + 12, 0xFF3A3D41);
        fontRenderer.drawStringWithShadow(label,
                x + (w - fontRenderer.getStringWidth(label)) / 2, y + 3, TEXT);
    }

    private void drawAlternateView(int editorX) {
        if (view == View.STRUCTURE) {
            drawStructure(editorX + 4, TAB_H + 6);
        } else {
            int frameX = editorX + 4;
            int frameY = TAB_H + 2;
            int frameW = width - frameX - 4;
            int frameH = height - frameY - STATUS_H - 4;
            rect(frameX, frameY, frameX + frameW, frameY + frameH, 0xFF202326);
            rect(frameX, frameY, frameX + frameW, frameY + 18, 0xFF2D2D2D);
            rect(frameX, frameY, frameX + frameW, frameY + 1, 0xFF3A3D41);
            rect(frameX, frameY + frameH - 1, frameX + frameW, frameY + frameH, 0xFF3A3D41);
            fontRenderer.drawStringWithShadow("LOOT FORM", frameX + 8, frameY + 5, 0xFF7FD08A);
            JsonObject module = selectedModule();
            if (module != null) {
                drawModuleCard(module, editorX + 8, TAB_H + 26,
                        selectedNode.path().contains(".conditions["));
                drawTemplatePalette(editorX + 8, TAB_H + 150);
                return;
            }
            JsonObject entry = selectedEntry();
            if (selectedNode == null || entry == null) {
                fontRenderer.drawStringWithShadow("Select a simple item entry in Structure.",
                        editorX + 8, TAB_H + 26, MUTED);
            } else {
                String type = entry.has("type") ? entry.get("type").getAsString() : "?";
                if (isItemType(type)) {
                    String name = entry.has("name") ? entry.get("name").getAsString() : "?";
                    fontRenderer.drawStringWithShadow("ITEM CARD", editorX + 8, TAB_H + 26,
                            0xFFFFFFFF);
                    fontRenderer.drawStringWithShadow(name, editorX + 8, TAB_H + 40, KEY);
                    drawFieldCard(editorX + 8, TAB_H + 58, "WEIGHT", number(entry, "weight", 1));
                    JsonObject count = countFunction(entry);
                    drawFieldCard(editorX + 8, TAB_H + 82, "MIN",
                            count == null ? 1 : number(count, "min", 1));
                    drawFieldCard(editorX + 8, TAB_H + 106, "MAX",
                            count == null ? 1 : number(count, "max", 1));
                    fontRenderer.drawStringWithShadow("Click - / + to edit; saved as JSON.",
                            editorX + 8, TAB_H + 134, MUTED);
                } else {
                    drawComplexCard(entry, type, editorX + 8, TAB_H + 26);
                }
            }
            drawTemplatePalette(editorX + 8, TAB_H + 150);
        }
    }

    private void drawTemplatePalette(int x, int y) {
        fontRenderer.drawStringWithShadow("ADD ENTRY", x, y, 0xFFFFD700);
        String[] labels = {"ITEM", "TABLE", "EMPTY"};
        int[] widths = {36, 48, 48};
        int cursor = x;
        for (int i = 0; i < labels.length; i++) {
            rect(cursor, y + 12, cursor + widths[i], y + 26, 0xFF3A3D41);
            fontRenderer.drawStringWithShadow(labels[i], cursor + 5, y + 16, TEXT);
            cursor += widths[i] + 4;
        }
        int controls = y + 34;
        rect(x, controls, x + 80, controls + 14, 0xFF3A3D41);
        fontRenderer.drawStringWithShadow("POOL " + complexPoolIndex, x + 6, controls + 3, TEXT);
    }

    private void addChildToSelected(boolean table) {
        if (selectedNode == null) {
            return;
        }
        try {
            JsonElement root = new JsonParser().parse(buffer.getText());
            JsonElement element = elementAt(root, selectedNode.path());
            JsonObject entry = element != null && element.isJsonObject()
                    ? element.getAsJsonObject() : null;
            if (entry == null) {
                return;
            }
            JsonArray children = entry.has("children") && entry.get("children").isJsonArray()
                    ? entry.getAsJsonArray("children") : new JsonArray();
            JsonObject child = new JsonObject();
            if (table) {
                child.addProperty("type", "loot_table");
                child.addProperty("name", "minecraft:entities/pig");
            } else {
                child.addProperty("type", "item");
                child.addProperty("name", "minecraft:diamond");
                child.addProperty("weight", 1);
            }
            int index = children.size();
            children.add(child);
            entry.add("children", children);
            buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
            refreshStructure();
            selectedNode = findNodeByPath(selectedNode.path() + ".children[" + index + "]");
            status = "已插入子节点";
        } catch (RuntimeException error) {
            status = "插入子节点失败: " + error.getMessage();
        }
    }

    private void addComplexTemplate(int index) {
        // 1.12.2's LootEntry serializer knows only item / loot_table / empty. The 1.16.5
        // alternatives / group / sequence types do not exist here and would invalidate the table.
        String[] types = {"item", "loot_table", "empty"};
        if (index < 0 || index >= types.length) {
            return;
        }
        try {
            JsonElement parsed = new JsonParser().parse(buffer.getText());
            if (!parsed.isJsonObject()) {
                status = "根节点不是对象，不能添加模板";
                return;
            }
            JsonObject root = parsed.getAsJsonObject();
            JsonArray pools = root.has("pools") && root.get("pools").isJsonArray()
                    ? root.getAsJsonArray("pools") : new JsonArray();
            while (pools.size() <= complexPoolIndex) {
                JsonObject fresh = new JsonObject();
                fresh.addProperty("rolls", 1);
                fresh.add("entries", new JsonArray());
                pools.add(fresh);
            }
            JsonObject pool = pools.get(complexPoolIndex).getAsJsonObject();
            JsonArray entries = pool.has("entries") && pool.get("entries").isJsonArray()
                    ? pool.getAsJsonArray("entries") : new JsonArray();
            JsonObject entry = new JsonObject();
            entry.addProperty("type", types[index]);
            if ("item".equals(types[index])) {
                entry.addProperty("name", "minecraft:diamond");
                entry.addProperty("weight", 1);
            } else if ("loot_table".equals(types[index])) {
                entry.addProperty("name", "minecraft:entities/pig");
            }
            int newEntryIndex = entries.size();
            entries.add(entry);
            pool.add("entries", entries);
            root.add("pools", pools);
            buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
            refreshStructure();
            selectedNode = findNodeByPath("$.pools[" + complexPoolIndex
                    + "].entries[" + newEntryIndex + "]");
            status = "已插入复杂模板，请编辑后 Save";
            error = false;
        } catch (RuntimeException error) {
            status = "插入模板失败: " + error.getMessage();
        }
    }

    private JsonObject selectedModule() {
        if (selectedNode == null) {
            return null;
        }
        String path = selectedNode.path();
        if (!path.contains(".functions[") && !path.contains(".conditions[")) {
            return null;
        }
        try {
            JsonElement element = elementAt(new JsonParser().parse(buffer.getText()), path);
            return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException error) {
            return null;
        }
    }

    private void drawModuleCard(JsonObject module, int x, int y, boolean condition) {
        fontRenderer.drawStringWithShadow(condition ? "CONDITION CARD" : "FUNCTION CARD",
                x, y, 0xFFFFFFFF);
        String name = module.has(condition ? "condition" : "function")
                ? module.get(condition ? "condition" : "function").getAsString() : "?";
        fontRenderer.drawStringWithShadow(name, x, y + 14, KEY);
        if (module.has("chance")) {
            drawFieldCard(x, y + 58, "CHANCE %",
                    Math.round(module.get("chance").getAsFloat() * 100));
        }
        if (module.has("levels")) {
            fontRenderer.drawStringWithShadow("levels: " + module.get("levels").getAsInt(),
                    x, y + 58, TEXT);
        }
        if (module.has("count") && module.get("count").isJsonObject()) {
            JsonObject count = module.getAsJsonObject("count");
            drawFieldCard(x, y + 58, "MIN", number(count, "min", 1));
            drawFieldCard(x, y + 82, "MAX", number(count, "max", 1));
        }
        fontRenderer.drawStringWithShadow("Click - / + to edit; saved as JSON.",
                x, y + 108, MUTED);
    }

    private void drawComplexCard(JsonObject entry, String type, int x, int y) {
        fontRenderer.drawStringWithShadow("NODE CARD", x, y, 0xFFFFFFFF);
        fontRenderer.drawStringWithShadow(type, x, y + 14, KEY);
        if (entry.has("name")) {
            fontRenderer.drawStringWithShadow(entry.get("name").getAsString(), x, y + 28, STRING);
        }
        fontRenderer.drawStringWithShadow("1.12 entry types: item / loot_table / empty",
                x, y + 46, MUTED);
    }

    private void drawFieldCard(int x, int y, String label, int value) {
        rect(x, y, x + 180, y + 20, 0xFF252526);
        rect(x, y, x + 2, y + 20, 0xFF007ACC);
        fontRenderer.drawStringWithShadow(label, x + 8, y + 6, MUTED);
        fontRenderer.drawStringWithShadow(String.valueOf(value), x + 76, y + 6, TEXT);
        rect(x + 112, y + 3, x + 128, y + 17, 0xFF3A3D41);
        fontRenderer.drawStringWithShadow("-", x + 119, y + 6, TEXT);
        rect(x + 132, y + 3, x + 148, y + 17, 0xFF3A3D41);
        fontRenderer.drawStringWithShadow("+", x + 139, y + 6, TEXT);
    }

    private void drawActivityBar() {
        String[] labels = {"{}", "[]", "F", "?", "<"};
        for (int i = 0; i < labels.length; i++) {
            int y = 6 + i * 20;
            boolean active = (i == 0 && view == View.JSON)
                    || (i == 1 && view == View.STRUCTURE)
                    || (i == 2 && view == View.FORM);
            if (active) {
                rect(0, y - 2, 2, y + 14, 0xFFFFFFFF);
            }
            fontRenderer.drawStringWithShadow(clip(labels[i], ACTIVITY_W - 6), 4, y,
                    active ? 0xFFFFFFFF : 0xFF9A9A9A);
        }
    }

    private void drawStructure(int x, int y) {
        fontRenderer.drawStringWithShadow("STRUCTURE", x, y, MUTED);
        drawNode(structure, x, y + 11, 0);
    }

    private int drawNode(JsonStructureNode node, int x, int y, int depth) {
        if (y > height - STATUS_H - 10) {
            return y;
        }
        nodeRows.put(node, y);
        String prefix = node.children().isEmpty() ? "· " : (node.expanded() ? "▾ " : "▸ ");
        int maxWidth = Math.max(24, (view == View.STRUCTURE ? width - x - 12
                : editorX() - x - depth * 6 - 4));
        if (node == selectedNode) {
            rect(x + depth * 6 - 2, y - 1, width, y + 8, 0x33264F78);
        }
        fontRenderer.drawStringWithShadow(clip(prefix + node.label(), maxWidth),
                x + depth * 6, y, depth == 0 ? 0xFFFFFFFF : TEXT);
        int nextY = y + 9;
        if (node.expanded()) {
            for (JsonStructureNode child : node.children()) {
                nextY = drawNode(child, x, nextY, depth + 1);
            }
        }
        return nextY;
    }

    private void drawLine(String line, int x, int y, boolean current) {
        List<JsonTokenizer.Token> tokens = JsonTokenizer.tokenizeLine(line);
        int drawX = x - fontRenderer.getStringWidth(
                line.substring(0, Math.min(scrollColumn, line.length())));
        for (JsonTokenizer.Token token : tokens) {
            int start = Math.max(token.start(), scrollColumn);
            if (start >= token.end()) {
                continue;
            }
            String text = line.substring(start, token.end());
            fontRenderer.drawStringWithShadow(text,
                    drawX + fontRenderer.getStringWidth(line.substring(scrollColumn, start)), y,
                    color(token.type()));
        }
        if (current) {
            int cursorX = x + fontRenderer.getStringWidth(
                    line.substring(0, Math.min(buffer.getCursorColumn(), line.length())))
                    - fontRenderer.getStringWidth(
                    line.substring(0, Math.min(scrollColumn, line.length())));
            rect(cursorX, y - 1, cursorX + 1, y + LINE_H - 1, 0xFFFFFFFF);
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

    private JsonStructureNode findNodeByPath(String path) {
        return findNodeByPath(structure, path);
    }

    private JsonStructureNode findNodeByPath(JsonStructureNode node, String path) {
        if (node.path().equals(path)) {
            return node;
        }
        for (JsonStructureNode child : node.children()) {
            JsonStructureNode found = findNodeByPath(child, path);
            if (found != null) {
                return found;
            }
        }
        return null;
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

    /** 1.12 uses bare entry/function names; accept the namespaced forms as well. */
    private static boolean isItemType(String type) {
        return "item".equals(type) || "minecraft:item".equals(type);
    }

    private static boolean isFunction(String name, String bare) {
        return bare.equals(name) || ("minecraft:" + bare).equals(name);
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
            if (function.has("function")
                    && isFunction(function.get("function").getAsString(), "set_count")) {
                return function.has("count") && function.get("count").isJsonObject()
                        ? function.getAsJsonObject("count") : function;
            }
        }
        return null;
    }

    private void adjustModule(String field, int delta) {
        JsonElement root = new JsonParser().parse(buffer.getText());
        JsonElement element = elementAt(root, selectedNode.path());
        JsonObject module = element != null && element.isJsonObject()
                ? element.getAsJsonObject() : null;
        if (module == null) {
            return;
        }
        if ("chance".equals(field)) {
            float chance = module.has("chance") ? module.get("chance").getAsFloat() : 0.01F;
            chance = Math.max(0.01F, Math.min(1.0F, chance + delta * 0.01F));
            module.addProperty("chance", Math.round(chance * 100F) / 100F);
        } else {
            JsonObject count = module.has("count") && module.get("count").isJsonObject()
                    ? module.getAsJsonObject("count") : new JsonObject();
            count.addProperty(field, Math.max(0, number(count, field, 1) + delta));
            module.add("count", count);
        }
        buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
        refreshStructure();
        status = "Module updated " + field;
    }

    private void adjust(String field, int delta) {
        JsonElement root = new JsonParser().parse(buffer.getText());
        JsonElement element = elementAt(root, entryPath());
        JsonObject entry = element != null && element.isJsonObject()
                ? element.getAsJsonObject() : null;
        if (entry == null) {
            return;
        }
        if ("weight".equals(field)) {
            entry.addProperty("weight", Math.max(1, number(entry, "weight", 1) + delta));
        } else {
            JsonObject count = countFunction(entry);
            if (count == null) {
                JsonObject function = new JsonObject();
                function.addProperty("function", "set_count");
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

    private int maxColumn() {
        int max = 0;
        for (String line : buffer.getLines()) {
            max = Math.max(max, line.length());
        }
        return max;
    }

    private void pushUndo() {
        undoStack.push(buffer.getText());
        while (undoStack.size() > 100) {
            undoStack.removeLast();
        }
        redoStack.clear();
    }

    private void undo() {
        if (undoStack.isEmpty()) {
            return;
        }
        redoStack.push(buffer.getText());
        buffer.setText(undoStack.pop());
        refreshStructure();
        status = "Undo";
    }

    private void redo() {
        if (redoStack.isEmpty()) {
            return;
        }
        undoStack.push(buffer.getText());
        buffer.setText(redoStack.pop());
        refreshStructure();
        status = "Redo";
    }

    private void copySelection() {
        if (buffer.hasSelection()) {
            GuiScreen.setClipboardString(buffer.selectedText());
            status = "Copied selection";
        }
    }

    private void cutSelection() {
        if (buffer.hasSelection()) {
            GuiScreen.setClipboardString(buffer.selectedText());
            pushUndo();
            buffer.deleteSelection();
            refreshStructure();
            status = "Cut selection";
        }
    }

    private void pasteClipboard() {
        String text = GuiScreen.getClipboardString();
        if (text != null && !text.isEmpty()) {
            pushUndo();
            buffer.insert(text);
            refreshStructure();
            status = "Pasted";
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        boolean control = isCtrlKeyDown();
        boolean shift = isShiftKeyDown();
        if (keyCode == Keyboard.KEY_ESCAPE) {
            closeEditor();
            return;
        }
        if (control) {
            if (keyCode == Keyboard.KEY_S) {
                save();
                return;
            }
            if (keyCode == Keyboard.KEY_C) {
                copySelection();
                return;
            }
            if (keyCode == Keyboard.KEY_X) {
                cutSelection();
                return;
            }
            if (keyCode == Keyboard.KEY_V) {
                pasteClipboard();
                return;
            }
            if (keyCode == Keyboard.KEY_A) {
                buffer.selectAll();
                return;
            }
            if (keyCode == Keyboard.KEY_Z) {
                if (shift) {
                    redo();
                } else {
                    undo();
                }
                return;
            }
            if (keyCode == Keyboard.KEY_Y) {
                redo();
                return;
            }
        }
        switch (keyCode) {
            case Keyboard.KEY_RETURN:
            case Keyboard.KEY_NUMPADENTER:
                pushUndo();
                buffer.newline();
                break;
            case Keyboard.KEY_BACK:
                pushUndo();
                buffer.backspace();
                break;
            case Keyboard.KEY_DELETE:
                pushUndo();
                buffer.delete();
                break;
            case Keyboard.KEY_LEFT:
                buffer.moveLeft(shift);
                break;
            case Keyboard.KEY_RIGHT:
                buffer.moveRight(shift);
                break;
            case Keyboard.KEY_UP:
                buffer.moveUp(shift);
                break;
            case Keyboard.KEY_DOWN:
                buffer.moveDown(shift);
                break;
            case Keyboard.KEY_HOME:
                buffer.home(shift);
                break;
            case Keyboard.KEY_END:
                buffer.end(shift);
                break;
            case Keyboard.KEY_TAB:
                pushUndo();
                buffer.insert("  ");
                break;
            default:
                if (!control && typedChar >= 32 && typedChar != 127) {
                    pushUndo();
                    buffer.insert(String.valueOf(typedChar));
                } else {
                    super.keyTyped(typedChar, keyCode);
                    return;
                }
                break;
        }
        refreshStructure();
        ensureCursorVisible();
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int mouseButton) throws IOException {
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            if (mouseY >= 4 && mouseY < 26) {
                view = View.JSON;
            } else if (mouseY >= 26 && mouseY < 48) {
                view = View.STRUCTURE;
            } else if (mouseY >= 48 && mouseY < 70) {
                view = View.FORM;
            } else if (mouseY >= 70 && mouseY < 86) {
                mc.displayGuiScreen(new LootStudioHelpScreen(this));
            } else if (mouseY >= 86 && mouseY < 108) {
                closeEditor();
            }
            return;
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
                    return;
                }
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 162 && mouseY <= TAB_H + 178) {
            int cursor = editorX() + 8;
            int[] widths = {36, 48, 48};
            for (int i = 0; i < widths.length; i++) {
                if (mouseX >= cursor && mouseX <= cursor + widths[i]) {
                    addComplexTemplate(i);
                    return;
                }
                cursor += widths[i] + 4;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 184 && mouseY <= TAB_H + 200) {
            int left = editorX() + 8;
            if (mouseX >= left && mouseX <= left + 80) {
                complexPoolIndex = (complexPoolIndex + 1) % 4;
                return;
            }
        }
        if (view == View.FORM && selectedModule() != null
                && mouseY >= TAB_H + 58 && mouseY <= TAB_H + 106) {
            if (mouseX >= editorX() + 8 + 112 && mouseX <= editorX() + 8 + 148) {
                int row = (mouseY - (TAB_H + 58)) / 24;
                boolean condition = selectedNode.path().contains(".conditions[");
                String field = condition ? "chance" : (row == 0 ? "min" : "max");
                boolean plus = mouseX >= editorX() + 8 + 132;
                adjustModule(field, plus ? 1 : -1);
                return;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 58 && mouseY <= TAB_H + 126) {
            String[] fields = {"weight", "min", "max"};
            int card = (mouseY - (TAB_H + 58)) / 24;
            if (card >= 0 && card < fields.length) {
                int relative = mouseX - (editorX() + 8);
                if (relative >= 112 && relative <= 128) {
                    adjust(fields[card], -1);
                    return;
                }
                if (relative >= 132 && relative <= 148) {
                    adjust(fields[card], 1);
                    return;
                }
            }
        }
        if (mouseY >= toolbarY() && mouseY <= toolbarY() + 12) {
            if (mouseX >= toolX() && mouseX <= toolX() + 34) {
                save();
                return;
            }
            if (mouseX >= toolX() + 38 && mouseX <= toolX() + 72) {
                closeEditor();
                return;
            }
            if (mouseX >= toolX() + 78 && mouseX <= toolX() + 112) {
                applyRepair();
                return;
            }
        }
        int sidebarW = sidebarWidth();
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            return;
        }
        if (sidebarW > 0 && mouseX < ACTIVITY_W + sidebarW) {
            return;
        }
        int gutterW = fontRenderer.getStringWidth(String.valueOf(buffer.lineCount())) + 8;
        int line = (mouseY - textTop()) / LINE_H + scrollLine;
        if (line < 0 || line >= buffer.lineCount()) {
            return;
        }
        int targetX = mouseX - editorX() - gutterW - 3;
        int column = 0;
        String text = buffer.line(line);
        while (column < text.length()
                && fontRenderer.getStringWidth(text.substring(0, column + 1)) <= targetX) {
            column++;
        }
        buffer.setCursor(line, column);
        ensureCursorVisible();
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            if (isShiftKeyDown()) {
                int maxCol = maxColumn();
                scrollColumn = Math.max(0, Math.min(maxCol,
                        scrollColumn - (int) Math.signum(wheel) * 4));
            } else {
                scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                        scrollLine - (int) Math.signum(wheel) * 3));
            }
        }
    }

    private void ensureCursorVisible() {
        if (fontRenderer == null) {
            return;
        }
        int visible = Math.max(1, (height - textTop() - STATUS_H - 5) / LINE_H);
        if (buffer.getCursorLine() < scrollLine) {
            scrollLine = buffer.getCursorLine();
        } else if (buffer.getCursorLine() >= scrollLine + visible) {
            scrollLine = buffer.getCursorLine() - visible + 1;
        }
        scrollLine = Math.max(0, Math.min(scrollLine,
                Math.max(0, buffer.lineCount() - 1)));

        int gutterW = fontRenderer.getStringWidth(String.valueOf(buffer.lineCount())) + 8;
        int codeX = editorX() + gutterW + 3;
        int visibleWidth = Math.max(1, width - codeX - 8);
        String line = buffer.line(buffer.getCursorLine());
        int cursorColumn = buffer.getCursorColumn();
        if (cursorColumn < scrollColumn) {
            scrollColumn = cursorColumn;
        } else {
            while (scrollColumn < cursorColumn
                    && fontRenderer.getStringWidth(line.substring(scrollColumn, cursorColumn)) > visibleWidth) {
                scrollColumn++;
            }
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
