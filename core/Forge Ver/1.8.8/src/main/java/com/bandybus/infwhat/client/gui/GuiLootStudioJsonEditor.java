package com.bandybus.infwhat.client.gui;

import com.bandybus.infwhat.client.gui.json.JsonRepair;
import com.bandybus.infwhat.client.gui.json.JsonStructureNode;
import com.bandybus.infwhat.client.gui.json.JsonTextBuffer;
import com.bandybus.infwhat.client.gui.json.JsonTokenizer;
import com.bandybus.infwhat.network.ModNetworking;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.util.ResourceLocation;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** VS Code style loot-table JSON editor: text, structure tree and form views. */
public class GuiLootStudioJsonEditor extends GuiScreen {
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

    private final String entityName;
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
    private final Map<JsonStructureNode, Integer> nodeRows = new IdentityHashMap<JsonStructureNode, Integer>();
    private JsonStructureNode selectedNode;

    private enum View {
        JSON, STRUCTURE, FORM
    }

    public GuiLootStudioJsonEditor(String entityName, ResourceLocation tableId, String json) {
        this.entityName = entityName == null ? "" : entityName;
        this.tableId = tableId;
        this.buffer = new JsonTextBuffer(json == null || json.trim().isEmpty() ? "{}" : json);
        refreshStructure();
    }

    public GuiLootStudioJsonEditor(String entityName, ResourceLocation tableId, String json,
                                   boolean startForm) {
        this(entityName, tableId, json);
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
        mc.displayGuiScreen(new GuiLootStudioDetail(entityName, tableId));
    }

    private void openHelp() {
        mc.displayGuiScreen(new GuiLootStudioHelp(this));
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
        ModNetworking.sendLootStudioSaveJson(entityName, json);
        buffer.markSaved();
        status = "保存中...";
        error = false;
    }

    @Override
    public void drawDefaultBackground() {
        super.drawDefaultBackground();
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        int sidebarW = sidebarWidth();
        int editorX = editorX();
        GuiCompat.rect(0, 0, width, height, BG);
        GuiCompat.rect(0, 0, ACTIVITY_W, height, ACTIVITY_BG);
        GuiCompat.rect(ACTIVITY_W, 0, ACTIVITY_W + sidebarW, height, SIDEBAR_BG);
        GuiCompat.rect(editorX, 0, width, TAB_H, TAB_BG);
        GuiCompat.text(tableId == null ? "?" : tableId.toString(), editorX + 4, 4, TEXT);
        drawActivityBar();
        if (sidebarW > 0 && view == View.JSON) {
            drawStructure(ACTIVITY_W + 4, TAB_H + 4);
        }

        if (view != View.JSON) {
            drawAlternateView(editorX);
            super.drawScreen(mouseX, mouseY, partialTicks);
            return;
        }

        int textTop = textTop();
        int visibleLines = Math.max(1, (height - textTop - STATUS_H - 5) / LINE_H);
        if (buffer.getCursorLine() < scrollLine) {
            scrollLine = buffer.getCursorLine();
        } else if (buffer.getCursorLine() >= scrollLine + visibleLines) {
            scrollLine = buffer.getCursorLine() - visibleLines + 1;
        }

        int gutterW = GuiCompat.width(String.valueOf(buffer.lineCount())) + 8;
        GuiCompat.rect(editorX, TAB_H, editorX + gutterW, height - STATUS_H, 0xFF1E1E1E);
        List<String> lines = buffer.getLines();
        for (int i = 0; i < visibleLines && scrollLine + i < lines.size(); i++) {
            int lineIndex = scrollLine + i;
            int y = textTop + i * LINE_H;
            if (lineIndex == errorLine) {
                GuiCompat.rect(editorX + gutterW, y - 1, width, y + LINE_H - 1, 0x55F44747);
            }
            if (lineIndex == buffer.getCursorLine()) {
                GuiCompat.rect(editorX + gutterW, y - 1, width, y + LINE_H - 1, CURRENT_LINE);
            }
            String number = String.valueOf(lineIndex + 1);
            GuiCompat.text(number, editorX + gutterW - 3 - GuiCompat.width(number), y, MUTED);
            drawLine(lines.get(lineIndex), editorX + gutterW + 3, y, lineIndex == buffer.getCursorLine());
        }

        drawHeader(toolX(), toolbarY(), 34, "SAVE");
        drawHeader(toolX() + 38, toolbarY(), 34, "BACK");
        drawHeader(toolX() + 78, toolbarY(), 34, "FIX");
        GuiCompat.rect(editorX + gutterW, barY(), width - 4, barY() + 3, 0xFF3A3A3A);
        int maxCol = maxColumn();
        int barW = Math.max(20, width - editorX - gutterW - 4);
        int thumbW = Math.max(16, maxCol == 0 ? barW : barW * 32 / (maxCol + 32));
        int thumbX = editorX + gutterW + (maxCol == 0 ? 0 : (barW - thumbW) * scrollColumn / maxCol);
        GuiCompat.rect(thumbX, barY(), thumbX + thumbW, barY() + 3, 0xFF007ACC);

        int statusY = height - STATUS_H;
        GuiCompat.rect(0, statusY, width, height, STATUS_BG);
        GuiCompat.text(error ? "JSON 错误" : "JSON", 4, statusY + 3, 0xFFFFFFFF);
        GuiCompat.text("Ln " + (buffer.getCursorLine() + 1) + ", Col "
                + (buffer.getCursorColumn() + 1), 64, statusY + 3, 0xFFFFFFFF);
        GuiCompat.text(status, width - 4 - GuiCompat.width(status), statusY + 3, 0xFFFFFFFF);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void drawHeader(int x, int y, int w, String label) {
        GuiCompat.rect(x, y, x + w, y + 12, 0xFF3A3D41);
        GuiCompat.text(label, x + (w - GuiCompat.width(label)) / 2, y + 3, TEXT);
    }

    private void drawAlternateView(int editorX) {
        if (view == View.STRUCTURE) {
            drawStructure(editorX + 4, TAB_H + 6);
        } else {
            int frameX = editorX + 4;
            int frameY = TAB_H + 2;
            int frameW = width - frameX - 4;
            int frameH = height - frameY - STATUS_H - 4;
            GuiCompat.rect(frameX, frameY, frameX + frameW, frameY + frameH, 0xFF202326);
            GuiCompat.rect(frameX, frameY, frameX + frameW, frameY + 18, 0xFF2D2D2D);
            GuiCompat.rect(frameX, frameY, frameX + frameW, frameY + 1, 0xFF3A3D41);
            GuiCompat.rect(frameX, frameY + frameH - 1, frameX + frameW, frameY + frameH, 0xFF3A3D41);
            GuiCompat.text("LOOT FORM", frameX + 8, frameY + 5, 0xFF7FD08A);
            JsonObject module = selectedModule();
            if (module != null) {
                drawModuleCard(module, editorX + 8, TAB_H + 26,
                        selectedNode.path().contains(".conditions["));
                drawTemplatePalette(editorX + 8, TAB_H + 150);
                return;
            }
            JsonObject entry = selectedEntry();
            if (selectedNode == null || entry == null) {
                GuiCompat.text("Select a simple item entry in Structure.",
                        editorX + 8, TAB_H + 26, MUTED);
            } else {
                String type = entry.has("type") ? entry.get("type").getAsString() : "?";
                if (isItemType(type)) {
                    String name = entry.has("name") ? entry.get("name").getAsString() : "?";
                    GuiCompat.text("ITEM CARD", editorX + 8, TAB_H + 26, 0xFFFFFFFF);
                    GuiCompat.text(name, editorX + 8, TAB_H + 40, KEY);
                    drawFieldCard(editorX + 8, TAB_H + 58, "WEIGHT", number(entry, "weight", 1));
                    JsonObject count = countFunction(entry);
                    drawFieldCard(editorX + 8, TAB_H + 82, "MIN", count == null ? 1 : number(count, "min", 1));
                    drawFieldCard(editorX + 8, TAB_H + 106, "MAX", count == null ? 1 : number(count, "max", 1));
                    GuiCompat.text("Click - / + to edit; saved as JSON.",
                            editorX + 8, TAB_H + 134, MUTED);
                } else {
                    drawComplexCard(entry, type, editorX + 8, TAB_H + 26);
                }
            }
            drawTemplatePalette(editorX + 8, TAB_H + 150);
        }
    }

    private void drawTemplatePalette(int x, int y) {
        GuiCompat.text("ADD COMPLEX", x, y, 0xFFFFD700);
        String[] labels = {"ALT", "GROUP", "SEQ", "TABLE", "EMPTY"};
        int[] widths = {36, 48, 36, 48, 48};
        int cursor = x;
        for (int i = 0; i < labels.length; i++) {
            GuiCompat.rect(cursor, y + 12, cursor + widths[i], y + 26, 0xFF3A3D41);
            GuiCompat.text(labels[i], cursor + 5, y + 16, TEXT);
            cursor += widths[i] + 4;
        }
        int controls = y + 34;
        GuiCompat.text("CHILD " + complexChildCount, x, controls + 4, MUTED);
        GuiCompat.rect(x + 64, controls, x + 82, controls + 14, 0xFF3A3D41);
        GuiCompat.text("-", x + 71, controls + 3, TEXT);
        GuiCompat.rect(x + 86, controls, x + 104, controls + 14, 0xFF3A3D41);
        GuiCompat.text("+", x + 93, controls + 3, TEXT);
        GuiCompat.rect(x + 112, controls, x + 190, controls + 14, 0xFF3A3D41);
        GuiCompat.text(complexTableChild ? "TYPE TABLE" : "TYPE ITEM", x + 117, controls + 3, TEXT);
        GuiCompat.rect(x + 196, controls, x + 264, controls + 14, 0xFF3A3D41);
        GuiCompat.text("POOL " + complexPoolIndex, x + 201, controls + 3, TEXT);
    }

    private void addChildToSelected(boolean table) {
        if (selectedNode == null) {
            return;
        }
        try {
            JsonElement root = new JsonParser().parse(buffer.getText());
            JsonElement element = elementAt(root, selectedNode.path());
            JsonObject entry = element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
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
        String[] types = {"alternatives", "group", "sequence", "loot_table", "empty"};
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
            if ("loot_table".equals(types[index])) {
                entry.addProperty("name", "minecraft:entities/pig");
            } else if (!"empty".equals(types[index])) {
                JsonArray children = new JsonArray();
                int count = Math.max(1, Math.min(4, complexChildCount));
                for (int i = 0; i < count; i++) {
                    JsonObject child = new JsonObject();
                    if (complexTableChild) {
                        child.addProperty("type", "loot_table");
                        child.addProperty("name", "minecraft:entities/pig");
                    } else {
                        child.addProperty("type", "item");
                        child.addProperty("name", "minecraft:diamond");
                        child.addProperty("weight", 1);
                    }
                    children.add(child);
                }
                entry.add("children", children);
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

    private static boolean isItemType(String type) {
        return "item".equals(type) || "minecraft:item".equals(type);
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
        GuiCompat.text(condition ? "CONDITION CARD" : "FUNCTION CARD", x, y, 0xFFFFFFFF);
        String name = module.has(condition ? "condition" : "function")
                ? module.get(condition ? "condition" : "function").getAsString() : "?";
        GuiCompat.text(name, x, y + 14, KEY);
        if (module.has("chance")) {
            drawFieldCard(x, y + 58, "CHANCE %",
                    Math.round(module.get("chance").getAsFloat() * 100));
        }
        if (module.has("levels")) {
            GuiCompat.text("levels: " + module.get("levels").getAsInt(), x, y + 58, TEXT);
        }
        if (module.has("count") && module.get("count").isJsonObject()) {
            JsonObject count = module.getAsJsonObject("count");
            drawFieldCard(x, y + 58, "MIN", number(count, "min", 1));
            drawFieldCard(x, y + 82, "MAX", number(count, "max", 1));
        }
        GuiCompat.text("Click - / + to edit; saved as JSON.", x, y + 108, MUTED);
    }

    private void drawComplexCard(JsonObject entry, String type, int x, int y) {
        GuiCompat.text("NODE CARD", x, y, 0xFFFFFFFF);
        GuiCompat.text(type, x, y + 14, KEY);
        if (entry.has("name")) {
            GuiCompat.text(entry.get("name").getAsString(), x, y + 28, STRING);
        }
        JsonArray children = entry.has("children") && entry.get("children").isJsonArray()
                ? entry.getAsJsonArray("children") : new JsonArray();
        GuiCompat.text("children: " + children.size(), x, y + 46, MUTED);
        for (int i = 0; i < Math.min(4, children.size()); i++) {
            JsonElement child = children.get(i);
            String label = "?";
            if (child.isJsonObject()) {
                JsonObject object = child.getAsJsonObject();
                String childType = object.has("type") ? object.get("type").getAsString() : "?";
                String childName = object.has("name") ? object.get("name").getAsString() : "";
                label = childType + (childName.isEmpty() ? "" : " · " + childName);
            }
            GuiCompat.text("• " + label, x + 8, y + 60 + i * 12, TEXT);
        }
        GuiCompat.rect(x, y + 104, x + 54, y + 118, 0xFF3A3D41);
        GuiCompat.text("+ ITEM", x + 6, y + 107, TEXT);
        GuiCompat.rect(x + 58, y + 104, x + 114, y + 118, 0xFF3A3D41);
        GuiCompat.text("+ TABLE", x + 64, y + 107, TEXT);
    }

    private void drawFieldCard(int x, int y, String label, int value) {
        GuiCompat.rect(x, y, x + 180, y + 20, 0xFF252526);
        GuiCompat.rect(x, y, x + 2, y + 20, 0xFF007ACC);
        GuiCompat.text(label, x + 8, y + 6, MUTED);
        GuiCompat.text(String.valueOf(value), x + 76, y + 6, TEXT);
        GuiCompat.rect(x + 112, y + 3, x + 128, y + 17, 0xFF3A3D41);
        GuiCompat.text("-", x + 119, y + 6, TEXT);
        GuiCompat.rect(x + 132, y + 3, x + 148, y + 17, 0xFF3A3D41);
        GuiCompat.text("+", x + 139, y + 6, TEXT);
    }

    private void drawActivityBar() {
        String[] labels = {"{}", "[]", "F", "?", "<"};
        for (int i = 0; i < labels.length; i++) {
            int y = 6 + i * 20;
            boolean active = (i == 0 && view == View.JSON)
                    || (i == 1 && view == View.STRUCTURE)
                    || (i == 2 && view == View.FORM);
            if (active) {
                GuiCompat.rect(0, y - 2, 2, y + 14, 0xFFFFFFFF);
            }
            GuiCompat.text(GuiCompat.clip(labels[i], ACTIVITY_W - 6), 4, y,
                    active ? 0xFFFFFFFF : 0xFF9A9A9A);
        }
    }

    private void drawStructure(int x, int y) {
        GuiCompat.text("STRUCTURE", x, y, MUTED);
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
            GuiCompat.rect(x + depth * 6 - 2, y - 1, width, y + 8, 0x33264F78);
        }
        GuiCompat.text(GuiCompat.clip(prefix + node.label(), maxWidth),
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
        int drawX = x - GuiCompat.width(line.substring(0, Math.min(scrollColumn, line.length())));
        for (JsonTokenizer.Token token : tokens) {
            int start = Math.max(token.start(), scrollColumn);
            if (start >= token.end()) {
                continue;
            }
            String text = line.substring(start, token.end());
            GuiCompat.text(text, drawX + GuiCompat.width(line.substring(scrollColumn, start)), y,
                    color(token.type()));
        }
        if (current) {
            int cursorX = x + GuiCompat.width(line.substring(0, Math.min(buffer.getCursorColumn(), line.length())))
                    - GuiCompat.width(line.substring(0, Math.min(scrollColumn, line.length())));
            GuiCompat.rect(cursorX, y - 1, cursorX + 1, y + LINE_H - 1, 0xFFFFFFFF);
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

    private static JsonObject countFunction(JsonObject entry) {
        if (entry == null || !entry.has("functions") || !entry.get("functions").isJsonArray()) {
            return null;
        }
        for (JsonElement element : entry.getAsJsonArray("functions")) {
            if (!element.isJsonObject()) {
                continue;
            }
            JsonObject function = element.getAsJsonObject();
            if (function.has("function")) {
                String name = function.get("function").getAsString();
                if ("set_count".equals(name) || "minecraft:set_count".equals(name)) {
                    return function.has("count") && function.get("count").isJsonObject()
                            ? function.getAsJsonObject("count") : function;
                }
            }
        }
        return null;
    }

    private void adjustModule(String field, int delta) {
        JsonElement root = new JsonParser().parse(buffer.getText());
        JsonElement element = elementAt(root, selectedNode.path());
        JsonObject module = element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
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
        if (control && keyCode == Keyboard.KEY_S) {
            save();
            return;
        }
        if (control && keyCode == Keyboard.KEY_C) {
            copySelection();
            return;
        }
        if (control && keyCode == Keyboard.KEY_X) {
            cutSelection();
            return;
        }
        if (control && keyCode == Keyboard.KEY_V) {
            pasteClipboard();
            return;
        }
        if (control && keyCode == Keyboard.KEY_A) {
            buffer.selectAll();
            return;
        }
        if (control && keyCode == Keyboard.KEY_Z) {
            if (shift) {
                redo();
            } else {
                undo();
            }
            return;
        }
        if (control && keyCode == Keyboard.KEY_Y) {
            redo();
            return;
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
            } else if (mouseY >= 70 && mouseY < 92) {
                openHelp();
                return;
            } else if (mouseY >= 92 && mouseY < 114) {
                closeEditor();
                return;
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
        if (view == View.FORM && selectedEntry() != null
                && mouseY >= TAB_H + 132 && mouseY <= TAB_H + 146) {
            int left = editorX() + 8;
            if (mouseX >= left && mouseX <= left + 54) {
                addChildToSelected(false);
                return;
            }
            if (mouseX >= left + 58 && mouseX <= left + 114) {
                addChildToSelected(true);
                return;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 162 && mouseY <= TAB_H + 178) {
            int cursor = editorX() + 8;
            int[] widths = {36, 48, 36, 48, 48};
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
            if (mouseX >= left + 64 && mouseX <= left + 82) {
                complexChildCount = Math.max(1, complexChildCount - 1);
                return;
            }
            if (mouseX >= left + 86 && mouseX <= left + 104) {
                complexChildCount = Math.min(4, complexChildCount + 1);
                return;
            }
            if (mouseX >= left + 112 && mouseX <= left + 190) {
                complexTableChild = !complexTableChild;
                return;
            }
            if (mouseX >= left + 196 && mouseX <= left + 264) {
                complexPoolIndex = (complexPoolIndex + 1) % 4;
                return;
            }
        }
        if (view == View.FORM && selectedModule() != null
                && mouseY >= TAB_H + 58 && mouseY <= TAB_H + 106) {
            if (mouseX >= editorX() + 8 + 112 && mouseX <= editorX() + 8 + 148) {
                int row = (int) ((mouseY - (TAB_H + 58)) / 24);
                boolean condition = selectedNode.path().contains(".conditions[");
                String field = condition ? "chance" : (row == 0 ? "min" : "max");
                boolean plus = mouseX >= editorX() + 8 + 132;
                adjustModule(field, plus ? 1 : -1);
                return;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 58 && mouseY <= TAB_H + 126) {
            String[] fields = {"weight", "min", "max"};
            int card = (int) ((mouseY - (TAB_H + 58)) / 24);
            if (card >= 0 && card < fields.length) {
                double relative = mouseX - (editorX() + 8);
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
        int gutterW = GuiCompat.width(String.valueOf(buffer.lineCount())) + 8;
        int line = (int) ((mouseY - textTop()) / LINE_H) + scrollLine;
        if (line < 0 || line >= buffer.lineCount()) {
            return;
        }
        int targetX = (int) mouseX - editorX() - gutterW - 3;
        int column = 0;
        if (targetX < 0) {
            targetX = 0;
        }
        String text = buffer.line(line);
        while (column < text.length() && GuiCompat.width(text.substring(0, column + 1)) <= targetX) {
            column++;
        }
        buffer.setCursor(line, column);
    }

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                    scrollLine - (int) Math.signum(wheel) * 3));
        }
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
