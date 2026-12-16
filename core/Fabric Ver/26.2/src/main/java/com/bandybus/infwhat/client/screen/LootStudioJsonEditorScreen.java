package com.bandybus.infwhat.client.screen;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.CharacterEvent;

import com.bandybus.infwhat.client.screen.json.JsonRepair;
import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import com.bandybus.infwhat.client.screen.json.JsonTextBuffer;
import com.bandybus.infwhat.client.screen.json.JsonTokenizer;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map;

/** VS Code inspired in-game JSON editor for one loot table. */
public class LootStudioJsonEditorScreen extends Screen {

    private static final int ACTIVITY_W = 22;
    private static final int SIDEBAR_W = 118;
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
    private static final int BRACKET = 0xFFFFD700;

    private final EntityType<?> entityType;
    private final Identifier tableId;
    private final JsonTextBuffer buffer;
    private JsonStructureNode structure;
    private int scrollLine;
    private int lastCursorLine = -1;
    private int lastCursorColumn = -1;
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
    private int structureScroll;
    private final Map<Integer, JsonStructureNode> childRows = new HashMap<>();
    private String complexItemId = "minecraft:diamond";
    private boolean editingItemId;
    private final Deque<String> undoStack = new ArrayDeque<>();
    private final Deque<String> redoStack = new ArrayDeque<>();
    private float zoom = 1.0F;
    private boolean horizontalDrag;
    private View view = View.JSON;
    private final Map<JsonStructureNode, Integer> nodeRows = new IdentityHashMap<>();
    private JsonStructureNode selectedNode;

    private enum View {
        JSON, STRUCTURE, FORM
    }

    public LootStudioJsonEditorScreen(EntityType<?> entityType, Identifier tableId, String json) {
        super(Component.literal("生物掉落表编辑器 · JSON"));
        this.entityType = entityType;
        this.tableId = tableId;
        this.buffer = new JsonTextBuffer(json == null || json.isBlank() ? "{}" : json);
        refreshStructure();
    }

    public LootStudioJsonEditorScreen(EntityType<?> entityType, Identifier tableId,
                                      String json, boolean startForm) {
        this(entityType, tableId, json);
        if (startForm) {
            this.view = View.FORM;
        }
    }

    @Override
    protected void init() {
        // Toolbar is drawn by the screen itself; no Screen widgets are used.
    }

    private int sidebarWidth() {
        return width >= 460 ? SIDEBAR_W : 0;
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

    private int horizontalBarY() {
        return TAB_H + TOOL_H;
    }

    private int textTop() {
        return TAB_H + TOOL_H + 4;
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

    public void testSetJson(String json) {
        buffer.setText(json);
        refreshStructure();
    }

    public void testSave() {
        save();
    }

    private void setZoom(float value) {
        zoom = Math.max(0.75F, Math.min(2.0F, value));
        scrollColumn = 0;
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
        Minecraft.getInstance().gui.setScreen(new LootStudioDetailScreen(entityType));
    }

    private void refreshStructure() {
        structure = JsonStructureNode.build(buffer.getText());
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
            JsonParser.parseString(json);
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
                    JsonParser.parseString(repair.repaired());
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
        if (json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > 30000) {
            status = "表过大（>30 KB），请精简后再保存";
            error = true;
            return;
        }
        com.bandybus.infwhat.network.ModNetworking.sendLootStudioSaveJson(
                EntityType.getKey(entityType).toString(), json);
        buffer.markSaved();
        status = "保存中...";
        error = false;
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(0, 0, width, height, BG);
        graphics.fill(0, 0, ACTIVITY_W, height, ACTIVITY_BG);
        int sidebarW = sidebarWidth();
        graphics.fill(ACTIVITY_W, 0, ACTIVITY_W + sidebarW, height, SIDEBAR_BG);
        int editorX = editorX();
        int editorY = TAB_H;
        int editorW = width - editorX;
        graphics.fill(editorX, 0, width, TAB_H, TAB_BG);
        graphics.text(font, tableId.toString(), editorX + 4, 4, TEXT);
        drawActivityBar(graphics);

        if (sidebarW > 0) {
            graphics.enableScissor(ACTIVITY_W, TAB_H, ACTIVITY_W + sidebarW, height - STATUS_H);
            drawStructure(graphics, ACTIVITY_W + 4, TAB_H + 4);
            graphics.disableScissor();
        }

        if (view != View.JSON) {
            drawAlternateView(graphics, editorX);
            super.extractRenderState(graphics, mouseX, mouseY, partialTick);
            return;
        }

        int textTop = textTop();
        int lineHeight = Math.max(7, Math.round(LINE_H * zoom));
        int textHeight = height - textTop - STATUS_H - 5;
        int visibleLines = Math.max(1, textHeight / lineHeight);
        if (buffer.getCursorLine() != lastCursorLine
                || buffer.getCursorColumn() != lastCursorColumn) {
            if (buffer.getCursorLine() < scrollLine) {
                scrollLine = buffer.getCursorLine();
            } else if (buffer.getCursorLine() >= scrollLine + visibleLines) {
                scrollLine = buffer.getCursorLine() - visibleLines + 1;
            }
            ensureColumnVisible(editorW);
            lastCursorLine = buffer.getCursorLine();
            lastCursorColumn = buffer.getCursorColumn();
        }

        int gutterW = Math.round((font.width(String.valueOf(buffer.lineCount())) + 8) * zoom);
        graphics.fill(editorX, editorY, editorX + gutterW, height - STATUS_H, 0xFF1E1E1E);
        List<String> lines = buffer.getLines();
        graphics.enableScissor(editorX, editorY, width, height - STATUS_H);
        graphics.pose().pushMatrix();
        graphics.pose().translate((float) (editorX + gutterW + 3), (float) textTop);
        graphics.pose().scale(zoom, zoom);
        for (int i = 0; i < visibleLines && scrollLine + i < lines.size(); i++) {
            int lineIndex = scrollLine + i;
            int y = i * LINE_H;
            if (buffer.hasSelection()
                    && lineIndex >= buffer.selectionStartLine()
                    && lineIndex <= buffer.selectionEndLine()) {
                String text = lines.get(lineIndex);
                int start = lineIndex == buffer.selectionStartLine()
                        ? Math.min(buffer.selectionStartColumn(), text.length()) : 0;
                int end = lineIndex == buffer.selectionEndLine()
                        ? Math.min(buffer.selectionEndColumn(), text.length()) : text.length();
                int x1 = font.width(text.substring(0, start));
                int x2 = font.width(text.substring(0, end));
                graphics.fill(x1 - 1, y - 1, x2 + 1, y + LINE_H - 1, 0x663A6EA5);
            }
            if (lineIndex == errorLine) {
                graphics.fill(-3, y - 1, Math.round((editorW - gutterW) / zoom), y + LINE_H - 1, 0x55F44747);
            }
            if (lineIndex == buffer.getCursorLine()) {
                graphics.fill(-3, y - 1, Math.round((editorW - gutterW) / zoom), y + LINE_H - 1, CURRENT_LINE);
            }
            String number = String.valueOf(lineIndex + 1);
            graphics.text(font, number, -6 - font.width(number), y, MUTED);
            drawLine(graphics, lines.get(lineIndex), 0, y, lineIndex == buffer.getCursorLine());
        }
        graphics.pose().popMatrix();
        graphics.disableScissor();

        drawHorizontalBar(graphics, editorX, gutterW);
        drawHeaderButton(graphics, toolX(), toolbarY(), 34, "SAVE");
        drawHeaderButton(graphics, toolX() + 38, toolbarY(), 34, "BACK");
        drawHeaderButton(graphics, toolX() + 78, toolbarY(), 28, "A-");
        drawHeaderButton(graphics, toolX() + 110, toolbarY(), 28, "A+");
        drawHeaderButton(graphics, toolX() + 144, toolbarY(), 28, "FIX");

        int trackTop = textTop();
        int trackBottom = height - STATUS_H - 2;
        int track = Math.max(1, trackBottom - trackTop);
        int visible = Math.max(1, track / lineHeight);
        if (buffer.lineCount() > visible) {
            int thumb = Math.max(10, track * visible / buffer.lineCount());
            int maxScroll = Math.max(1, buffer.lineCount() - visible);
            int thumbY = trackTop + (track - thumb) * scrollLine / maxScroll;
            graphics.fill(width - 4, trackTop, width - 1, trackBottom, 0xFF333333);
            graphics.fill(width - 4, thumbY, width - 1, thumbY + thumb, 0xFF007ACC);
            graphics.text(font, (scrollLine + 1) + "/" + buffer.lineCount(),
                    width - 52, trackBottom - 9, 0xFFAAAAAA);
        }
        int statusY = height - STATUS_H;
        graphics.fill(0, statusY, width, height, STATUS_BG);
        graphics.text(font, error ? "JSON 错误" : "JSON", 4, statusY + 3, 0xFFFFFFFF);
        graphics.text(font, "Ln " + (buffer.getCursorLine() + 1) + ", Col "
                + (buffer.getCursorColumn() + 1), 64, statusY + 3, 0xFFFFFFFF);
        String zoomText = "Zoom " + Math.round(zoom * 100) + "%";
        graphics.text(font, zoomText, width - 8 - font.width(zoomText), statusY + 3, 0xFFFFFFFF);
        graphics.text(font, status, width - 108 - font.width(status), statusY + 3, 0xFFFFFFFF);
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private void drawHeaderButton(GuiGraphicsExtractor graphics, int x, int y, int w, String label) {
        graphics.fill(x, y, x + w, y + 12, 0xFF3A3D41);
        graphics.text(font, label, x + (w - font.width(label)) / 2, y + 3, 0xFFD4D4D4);
    }

    private void drawHorizontalBar(GuiGraphicsExtractor graphics, int editorX, int gutterW) {
        int barX = editorX + gutterW;
        int barY = horizontalBarY();
        int barW = Math.max(20, width - barX - 4);
        graphics.fill(barX, barY, barX + barW, barY + 3, 0xFF3A3A3A);
        int maxCol = maxColumn();
        int thumbW = thumbWidth(barW, maxCol);
        int thumbX = barX + (maxCol == 0 ? 0 : Math.round((barW - thumbW) * scrollColumn / (float) maxCol));
        graphics.fill(thumbX, barY, thumbX + thumbW, barY + 3, 0xFF007ACC);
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

    private static int thumbWidth(int barW, int maxCol) {
        return Math.max(16, maxCol == 0 ? barW : Math.round(barW * 32.0F / (maxCol + 32.0F)));
    }

    private void drawAlternateView(GuiGraphicsExtractor graphics, int editorX) {
        if (view == View.STRUCTURE) {
            graphics.enableScissor(editorX, TAB_H, width, height - STATUS_H);
            drawStructure(graphics, editorX + 4, TAB_H + 6);
            graphics.disableScissor();
        } else {
            int frameX = editorX + 4;
            int frameY = TAB_H + 2;
            int frameW = width - frameX - 4;
            int frameH = height - frameY - STATUS_H - 4;
            graphics.fill(frameX, frameY, frameX + frameW, frameY + frameH, 0xFF202326);
            graphics.fill(frameX, frameY, frameX + frameW, frameY + 18, 0xFF2D2D2D);
            graphics.fill(frameX, frameY, frameX + frameW, frameY + 1, 0xFF3A3D41);
            graphics.fill(frameX, frameY + frameH - 1, frameX + frameW, frameY + frameH, 0xFF3A3D41);
            graphics.text(font, "LOOT FORM", frameX + 8, frameY + 5, 0xFF7FD08A);
            int nodesX = frameX + frameW - 128;
            graphics.fill(nodesX, frameY + 2, nodesX + 60, frameY + 16, 0xFF3A3D41);
            graphics.text(font, "NODES", nodesX + 7, frameY + 5, TEXT);
            graphics.fill(nodesX + 64, frameY + 2, nodesX + 124, frameY + 16, 0xFF3A3D41);
            graphics.text(font, "PARENT", nodesX + 69, frameY + 5, TEXT);
            JsonObject module = selectedModule();
            if (module != null) {
                drawModuleCard(graphics, module, editorX + 8, TAB_H + 26,
                        selectedNode.path().contains(".conditions["));
                drawTemplatePalette(graphics, editorX + 8, TAB_H + 150);
                return;
            }
            JsonObject entry = selectedEntry();
            if (selectedNode == null || entry == null) {
                graphics.text(font, "Select a simple item entry in Structure.",
                        editorX + 8, TAB_H + 26, MUTED);
            } else {
                String type = entry.has("type") ? entry.get("type").getAsString() : "?";
                if ("minecraft:item".equals(type)) {
                    String name = entry.has("name") ? entry.get("name").getAsString() : "?";
                    graphics.text(font, "ITEM CARD", editorX + 8, TAB_H + 26, 0xFFFFFFFF);
                    graphics.text(font, name, editorX + 8, TAB_H + 40, 0xFF9CDCFE);
                    drawFieldCard(graphics, editorX + 8, TAB_H + 58, "WEIGHT", number(entry, "weight", 1));
                    JsonObject count = countFunction(entry);
                    drawFieldCard(graphics, editorX + 8, TAB_H + 82, "MIN", count == null ? 1 : number(count, "min", 1));
                    drawFieldCard(graphics, editorX + 8, TAB_H + 106, "MAX", count == null ? 1 : number(count, "max", 1));
                    graphics.fill(editorX + 8, TAB_H + 128, editorX + 100, TAB_H + 142, 0xFF3A3D41);
                    graphics.text(font, "CHANGE ID", editorX + 14, TAB_H + 131, TEXT);
                } else {
                    drawComplexCard(graphics, entry, type, editorX + 8, TAB_H + 26);
                }
            }
            drawTemplatePalette(graphics, editorX + 8, TAB_H + 150);
        }
    }

    private void drawTemplatePalette(GuiGraphicsExtractor graphics, int x, int y) {
        graphics.text(font, "ADD COMPLEX", x, y, 0xFFFFD700);
        String[] labels = {"ALT", "GROUP", "SEQ", "TABLE", "EMPTY"};
        int[] widths = {36, 48, 36, 48, 48};
        int cursor = x;
        for (int i = 0; i < labels.length; i++) {
            graphics.fill(cursor, y + 12, cursor + widths[i], y + 26, 0xFF3A3D41);
            graphics.text(font, labels[i], cursor + 5, y + 16, TEXT);
            cursor += widths[i] + 4;
        }
        int controls = y + 34;
        graphics.text(font, "CHILD " + complexChildCount, x, controls + 4, MUTED);
        graphics.fill(x + 64, controls, x + 82, controls + 14, 0xFF3A3D41);
        graphics.text(font, "-", x + 71, controls + 3, TEXT);
        graphics.fill(x + 86, controls, x + 104, controls + 14, 0xFF3A3D41);
        graphics.text(font, "+", x + 93, controls + 3, TEXT);
        graphics.fill(x + 112, controls, x + 190, controls + 14, 0xFF3A3D41);
        graphics.text(font, complexTableChild ? "TYPE TABLE" : "TYPE ITEM", x + 117, controls + 3, TEXT);
        graphics.fill(x + 196, controls, x + 264, controls + 14, 0xFF3A3D41);
        graphics.text(font, "POOL " + complexPoolIndex, x + 201, controls + 3, TEXT);
    }

    public JsonStructureNode selectedNodeForPicker() {
        return selectedNode;
    }

    public List<JsonStructureNode> allNodes() {
        List<JsonStructureNode> out = new java.util.ArrayList<>();
        collectNodes(structure, out);
        return out;
    }

    private void collectNodes(JsonStructureNode node, List<JsonStructureNode> out) {
        out.add(node);
        for (JsonStructureNode child : node.children()) {
            collectNodes(child, out);
        }
    }

    public void selectNodeFromPicker(JsonStructureNode node) {
        if (node == null) {
            return;
        }
        selectedNode = node;
        syncItemField();
        view = View.FORM;
        status = "已选中: " + node.label();
    }

    private void selectParentNode() {
        JsonStructureNode parent = findParent(structure, selectedNode);
        if (parent != null) {
            selectNodeFromPicker(parent);
        }
    }

    private JsonStructureNode findParent(JsonStructureNode node, JsonStructureNode target) {
        for (JsonStructureNode child : node.children()) {
            if (child == target) {
                return node;
            }
            JsonStructureNode found = findParent(child, target);
            if (found != null) {
                return found;
            }
        }
        return null;
    }

    private void syncItemField() {
        JsonObject entry = selectedEntry();
        if (entry != null && entry.has("name")) {
            complexItemId = entry.get("name").getAsString();
        }
    }

    public void renameSelectedItem(String itemId) {
        this.complexItemId = itemId;
        applySelectedItemId();
    }

    private void applySelectedItemId() {
        if (selectedNode == null) {
            status = "先选中一个 item 条目";
            return;
        }
        try {
            JsonElement root = JsonParser.parseString(buffer.getText());
            JsonElement element = elementAt(root, entryPath());
            if (element == null || !element.isJsonObject()) {
                status = "当前节点不是 item";
                return;
            }
            JsonObject entry = element.getAsJsonObject();
            if (entry.has("type") && "minecraft:item".equals(entry.get("type").getAsString())) {
                entry.addProperty("name", complexItemId);
                buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
                refreshStructure();
                status = "已修改物品 ID，点顶部 SAVE 保存";
            } else {
                status = "当前节点不是 item，不能应用 ITEM ID";
            }
        } catch (RuntimeException error) {
            status = "修改失败: " + error.getMessage();
        }
    }

    private void deleteSelectedNode() {
        if (selectedNode == null) {
            return;
        }
        String path = selectedNode.path();
        int dot = path.lastIndexOf('.');
        if (dot < 0) {
            status = "不能删除根节点";
            return;
        }
        String parentPath = path.substring(0, dot);
        String token = path.substring(dot + 1);
        int bracket = token.indexOf('[');
        if (bracket < 0 || !token.endsWith("]")) {
            status = "当前节点不可删除";
            return;
        }
        String field = token.substring(0, bracket);
        int index;
        try {
            index = Integer.parseInt(token.substring(bracket + 1, token.length() - 1));
        } catch (NumberFormatException error) {
            return;
        }
        try {
            JsonElement root = JsonParser.parseString(buffer.getText());
            JsonElement parent = elementAt(root, parentPath);
            if (parent == null || !parent.isJsonObject()) {
                return;
            }
            JsonObject object = parent.getAsJsonObject();
            if (!object.has(field) || !object.get(field).isJsonArray()) {
                return;
            }
            JsonArray array = object.getAsJsonArray(field);
            if (index < 0 || index >= array.size()) {
                return;
            }
            array.remove(index);
            buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
            refreshStructure();
            selectedNode = findNodeByPath(parentPath);
            status = "已删除节点，点顶部 SAVE 保存";
        } catch (RuntimeException error) {
            status = "删除失败: " + error.getMessage();
        }
    }

    private void addChildToSelected(boolean table) {
        if (selectedNode == null) {
            return;
        }
        try {
            JsonElement root = JsonParser.parseString(buffer.getText());
            JsonElement element = elementAt(root, selectedNode.path());
            JsonObject entry = element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
            if (entry == null) {
                return;
            }
            JsonArray children = entry.has("children") && entry.get("children").isJsonArray()
                    ? entry.getAsJsonArray("children") : new JsonArray();
            JsonObject child = new JsonObject();
            if (table) {
                child.addProperty("type", "minecraft:loot_table");
                child.addProperty("name", "minecraft:entities/pig");
            } else {
                child.addProperty("type", "minecraft:item");
                child.addProperty("name", complexItemId);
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

    public void insertComplexWithId(int index, String itemId) {
        this.complexItemId = itemId;
        addComplexTemplate(index);
    }

    private void addComplexTemplate(int index) {
        String[] types = {"minecraft:alternatives", "minecraft:group", "minecraft:sequence",
                "minecraft:loot_table", "minecraft:empty"};
        if (index < 0 || index >= types.length) {
            return;
        }
        try {
            JsonElement parsed = JsonParser.parseString(buffer.getText());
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
            if ("minecraft:loot_table".equals(types[index])) {
                entry.addProperty("name", "minecraft:entities/pig");
            } else if (!"minecraft:empty".equals(types[index])) {
                JsonArray children = new JsonArray();
                int count = Math.max(1, Math.min(4, complexChildCount));
                for (int i = 0; i < count; i++) {
                    JsonObject child = new JsonObject();
                    if (complexTableChild) {
                        child.addProperty("type", "minecraft:loot_table");
                        child.addProperty("name", "minecraft:entities/pig");
                    } else {
                        child.addProperty("type", "minecraft:item");
                        child.addProperty("name", complexItemId);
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
            status = "已插入复杂模板，点顶部 SAVE 保存";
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
            JsonElement element = elementAt(JsonParser.parseString(buffer.getText()), path);
            return element != null && element.isJsonObject() ? element.getAsJsonObject() : null;
        } catch (RuntimeException error) {
            return null;
        }
    }

    private void drawModuleCard(GuiGraphicsExtractor graphics, JsonObject module, int x, int y, boolean condition) {
        graphics.text(font, condition ? "CONDITION CARD" : "FUNCTION CARD", x, y, 0xFFFFFFFF);
        String name = module.has(condition ? "condition" : "function")
                ? module.get(condition ? "condition" : "function").getAsString() : "?";
        graphics.text(font, name, x, y + 14, 0xFF9CDCFE);
        if (module.has("chance")) {
            drawFieldCard(graphics, x, y + 58, "CHANCE %",
                    Math.round(module.get("chance").getAsFloat() * 100));
        }
        if (module.has("levels")) {
            graphics.text(font, "levels: " + module.get("levels").getAsInt(), x, y + 58, TEXT);
        }
        if (module.has("count") && module.get("count").isJsonObject()) {
            JsonObject count = module.getAsJsonObject("count");
            drawFieldCard(graphics, x, y + 58, "MIN", number(count, "min", 1));
            drawFieldCard(graphics, x, y + 82, "MAX", number(count, "max", 1));
        }
        graphics.text(font, "Click - / + to edit; saved as JSON.", x, y + 108, MUTED);
    }

    private void drawComplexCard(GuiGraphicsExtractor graphics, JsonObject entry, String type, int x, int y) {
        childRows.clear();
        graphics.text(font, "NODE CARD", x, y, 0xFFFFFFFF);
        graphics.text(font, type, x, y + 14, 0xFF9CDCFE);
        if (entry.has("name")) {
            graphics.text(font, entry.get("name").getAsString(), x, y + 28, 0xFFCE9178);
        }
        JsonArray children = entry.has("children") && entry.get("children").isJsonArray()
                ? entry.getAsJsonArray("children") : new JsonArray();
        graphics.text(font, "children: " + children.size(), x, y + 46, MUTED);
        for (int i = 0; i < Math.min(4, children.size()); i++) {
            JsonElement child = children.get(i);
            String label = "?";
            if (child.isJsonObject()) {
                JsonObject object = child.getAsJsonObject();
                String childType = object.has("type") ? object.get("type").getAsString() : "?";
                String childName = object.has("name") ? object.get("name").getAsString() : "";
                label = childType + (childName.isEmpty() ? "" : " · " + childName);
            }
            graphics.text(font, "• " + label, x + 8, y + 60 + i * 12, TEXT);
            JsonStructureNode childNode = findNodeByPath(selectedNode.path() + ".children[" + i + "]");
            if (childNode != null) {
                childRows.put(y + 60 + i * 12, childNode);
            }
        }
        graphics.fill(x, y + 104, x + 54, y + 118, 0xFF3A3D41);
        graphics.text(font, "+ ITEM", x + 6, y + 107, TEXT);
        graphics.fill(x + 58, y + 104, x + 114, y + 118, 0xFF3A3D41);
        graphics.text(font, "+ TABLE", x + 64, y + 107, TEXT);
        graphics.fill(x + 118, y + 104, x + 180, y + 118, 0xFF5A2A2A);
        graphics.text(font, "DEL NODE", x + 124, y + 107, 0xFFFFDDDD);
    }

    private void drawFieldCard(GuiGraphicsExtractor graphics, int x, int y, String label, int value) {
        graphics.fill(x, y, x + 180, y + 20, 0xFF252526);
        graphics.fill(x, y, x + 2, y + 20, 0xFF007ACC);
        graphics.text(font, label, x + 8, y + 6, MUTED);
        graphics.text(font, String.valueOf(value), x + 76, y + 6, TEXT);
        graphics.fill(x + 112, y + 3, x + 128, y + 17, 0xFF3A3D41);
        graphics.text(font, "-", x + 119, y + 6, TEXT);
        graphics.fill(x + 132, y + 3, x + 148, y + 17, 0xFF3A3D41);
        graphics.text(font, "+", x + 139, y + 6, TEXT);
    }

    private JsonObject selectedEntry() {
        if (selectedNode == null) {
            return null;
        }
        try {
            JsonElement element = elementAt(JsonParser.parseString(buffer.getText()), entryPath());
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

    private void adjustModule(String field, int delta) {
        JsonElement root;
        try {
            root = JsonParser.parseString(buffer.getText());
        } catch (RuntimeException broken) {
            status = "JSON 语法错误，无法调整";
            error = true;
            return;
        }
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
        JsonElement root;
        try {
            root = JsonParser.parseString(buffer.getText());
        } catch (RuntimeException broken) {
            status = "JSON 语法错误，无法调整";
            error = true;
            return;
        }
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

    private void drawActivityBar(GuiGraphicsExtractor graphics) {
        String[] labels = {"{}", "☰", "▤", "?", "↩"};
        for (int i = 0; i < labels.length; i++) {
            int y = 6 + i * 20;
            boolean active = (i == 0 && view == View.JSON)
                    || (i == 1 && view == View.STRUCTURE)
                    || (i == 2 && view == View.FORM);
            if (active) {
                graphics.fill(0, y - 2, 2, y + 14, 0xFFFFFFFF);
            }
            graphics.text(font, labels[i], 7, y, active ? 0xFFFFFFFF : 0xFF9A9A9A);
        }
    }

    private void drawStructure(GuiGraphicsExtractor graphics, int x, int y) {
        nodeRows.clear();
        graphics.text(font, "STRUCTURE", x, y, MUTED);
        drawNode(graphics, structure, x, y + 11 - structureScroll, true, new java.util.ArrayList<>());
    }

    private int drawNode(GuiGraphicsExtractor graphics, JsonStructureNode node, int x, int y,
                         boolean last, java.util.List<Boolean> ancestors) {
        if (y > height - STATUS_H - 10) {
            return y;
        }
        nodeRows.put(node, y);
        int depth = ancestors.size();
        StringBuilder guide = new StringBuilder();
        if (depth > 0) {
            for (boolean ancestorLast : ancestors) {
                guide.append(ancestorLast ? "   " : "│  ");
            }
            guide.append(last ? "└─ " : "├─ ");
        }
        String icon = node.children().isEmpty() ? "· " : (node.expanded() ? "▾ " : "▸ ");
        int guideWidth = font.width(guide.toString());
        int maxWidth = Math.max(24, (view == View.STRUCTURE ? width - x - 12 : SIDEBAR_W - 8)
                - guideWidth);
        if (node == selectedNode) {
            graphics.fill(x - 2, y - 1, width, y + 8, 0x33264F78);
        }
        graphics.text(font, guide.toString(), x, y, 0xFF6A6A6A);
        graphics.text(font, clip(icon + node.label(), maxWidth),
                x + guideWidth, y, depth == 0 ? 0xFFFFFFFF : TEXT);
        int nextY = y + 9;
        if (node.expanded()) {
            for (int i = 0; i < node.children().size(); i++) {
                java.util.List<Boolean> next = new java.util.ArrayList<>(ancestors);
                next.add(last);
                nextY = drawNode(graphics, node.children().get(i), x, nextY,
                        i == node.children().size() - 1, next);
            }
        }
        return nextY;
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

    private void drawLine(GuiGraphicsExtractor graphics, String line, int x, int y, boolean current) {
        List<JsonTokenizer.Token> tokens = JsonTokenizer.tokenizeLine(line);
        int drawX = x - font.width(line.substring(0, Math.min(scrollColumn, line.length())));
        for (JsonTokenizer.Token token : tokens) {
            int start = Math.max(token.start(), scrollColumn);
            if (start >= token.end()) {
                continue;
            }
            String text = line.substring(start, token.end());
            int color = color(token.type());
            if (current && isBracketAtCursor(token)) {
                color = BRACKET;
            }
            graphics.text(font, text, drawX + font.width(line.substring(scrollColumn, start)), y, color);
        }
        if (current) {
            int cursorX = x + font.width(line.substring(0, Math.min(buffer.getCursorColumn(), line.length())))
                    - font.width(line.substring(0, Math.min(scrollColumn, line.length())));
            graphics.fill(cursorX, y - 1, cursorX + 1, y + LINE_H - 1, 0xFFFFFFFF);
        }
    }

    private boolean isBracketAtCursor(JsonTokenizer.Token token) {
        if (token.type() != JsonTokenizer.Type.PUNCTUATION) {
            return false;
        }
        int col = buffer.getCursorColumn();
        int i = Math.min(token.start(), token.end() - 1);
        return i == col || i + 1 == col;
    }

    private static int color(JsonTokenizer.Type type) {
        return switch (type) {
            case KEY -> KEY;
            case STRING -> STRING;
            case NUMBER -> NUMBER;
            case LITERAL -> LITERAL;
            case PUNCTUATION, WHITESPACE -> PUNCT;
            case ERROR -> ERROR;
        };
    }

    private void ensureColumnVisible(int editorW) {
        int usable = Math.max(20, Math.round((editorW - 34) / zoom));
        String line = buffer.line(buffer.getCursorLine());
        int cursor = Math.min(buffer.getCursorColumn(), line.length());
        scrollColumn = Math.max(0, Math.min(scrollColumn, cursor));
        while (scrollColumn < cursor && font.width(line.substring(scrollColumn, cursor)) > usable) {
            scrollColumn++;
        }
        while (scrollColumn > 0 && font.width(line.substring(scrollColumn, cursor)) > usable - 8) {
            scrollColumn--;
        }
    }

    private String prefix(int line) {
        String text = buffer.line(line);
        return text.substring(0, Math.min(scrollColumn, text.length()));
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
            Minecraft.getInstance().keyboardHandler.setClipboard(buffer.selectedText());
            status = "Copied selection";
        }
    }

    private void cutSelection() {
        if (buffer.hasSelection()) {
            Minecraft.getInstance().keyboardHandler.setClipboard(buffer.selectedText());
            pushUndo();
            buffer.deleteSelection();
            refreshStructure();
            status = "Cut selection";
        }
    }

    private void pasteClipboard() {
        String text = Minecraft.getInstance().keyboardHandler.getClipboard();
        if (text != null && !text.isEmpty()) {
            pushUndo();
            buffer.insert(text);
            refreshStructure();
            status = "Pasted";
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int scanCode = event.scancode();
        int modifiers = event.modifiers();
        boolean control = (modifiers & GLFW.GLFW_MOD_CONTROL) != 0;
        boolean shift = (modifiers & GLFW.GLFW_MOD_SHIFT) != 0;
        if (view == View.FORM && editingItemId) {
            if (keyCode == GLFW.GLFW_KEY_BACKSPACE && !complexItemId.isEmpty()) {
                complexItemId = complexItemId.substring(0, complexItemId.length() - 1);
            } else if (keyCode == GLFW.GLFW_KEY_ENTER) {
                editingItemId = false;
                applySelectedItemId();
            } else if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
                editingItemId = false;
            }
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            closeEditor();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_S) {
            save();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_C) {
            copySelection();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_X) {
            cutSelection();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_V) {
            pasteClipboard();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_A) {
            buffer.selectAll();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_Z) {
            if (shift) {
                redo();
            } else {
                undo();
            }
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_Y) {
            redo();
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_EQUAL) {
            setZoom(zoom + 0.25F);
            return true;
        }
        if (control && keyCode == GLFW.GLFW_KEY_MINUS) {
            setZoom(zoom - 0.25F);
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> {
                pushUndo();
                buffer.newline();
            }
            case GLFW.GLFW_KEY_BACKSPACE -> {
                pushUndo();
                buffer.backspace();
            }
            case GLFW.GLFW_KEY_DELETE -> {
                pushUndo();
                buffer.delete();
            }
            case GLFW.GLFW_KEY_LEFT -> {
                if (control) {
                    scrollColumn = Math.max(0, scrollColumn - 4);
                } else {
                    buffer.moveLeft(shift);
                }
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                if (control) {
                    scrollColumn += 4;
                } else {
                    buffer.moveRight(shift);
                }
            }
            case GLFW.GLFW_KEY_UP -> buffer.moveUp(shift);
            case GLFW.GLFW_KEY_DOWN -> buffer.moveDown(shift);
            case GLFW.GLFW_KEY_PAGE_UP -> scrollLine = Math.max(0, scrollLine - 12);
            case GLFW.GLFW_KEY_PAGE_DOWN -> scrollLine += 12;
            case GLFW.GLFW_KEY_HOME -> buffer.home(shift);
            case GLFW.GLFW_KEY_END -> buffer.end(shift);
            case GLFW.GLFW_KEY_TAB -> {
                pushUndo();
                buffer.insert("  ");
            }
            default -> {
                return super.keyPressed(event);
            }
        }
        refreshStructure();
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        char codePoint = (char) event.codepoint();
        if (view == View.FORM && editingItemId) {
            if (codePoint >= 32 && codePoint != 127) {
                complexItemId += codePoint;
            }
            return true;
        }
        if (codePoint >= 32 && codePoint != 127) {
            pushUndo();
            buffer.insert(String.valueOf(codePoint));
            refreshStructure();
            return true;
        }
        return super.charTyped(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = switch (event.button()) { case 1 -> 0; case 3 -> 1; default -> event.button(); };
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            if (mouseY >= 4 && mouseY < 26) {
                view = View.JSON;
            } else if (mouseY >= 26 && mouseY < 48) {
                view = View.STRUCTURE;
            } else if (mouseY >= 48 && mouseY < 70) {
                view = View.FORM;
            } else if (mouseY >= 64 && mouseY < 86) {
                Minecraft.getInstance().gui.setScreen(new LootStudioHelpScreen(this));
            } else if (mouseY >= 86 && mouseY < 108) {
                closeEditor();
            }
            return true;
        }
        if (sidebarWidth() > 0 && mouseX >= ACTIVITY_W && mouseX < ACTIVITY_W + sidebarWidth()
                || (view == View.STRUCTURE && mouseX >= editorX())) {
            for (Map.Entry<JsonStructureNode, Integer> entry : nodeRows.entrySet()) {
                if (mouseY >= entry.getValue() - 2 && mouseY <= entry.getValue() + 7) {
                    JsonStructureNode node = entry.getKey();
                    selectedNode = node;
                    syncItemField();
                    if (!node.children().isEmpty()) {
                        node.toggle();
                    } else {
                        jumpToNode(node);
                    }
                    return true;
                }
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 4 && mouseY <= TAB_H + 18) {
            int nodesX = width - 132;
            if (mouseX >= nodesX && mouseX <= nodesX + 60) {
                Minecraft.getInstance().gui.setScreen(new LootNodePickerScreen(this));
                return true;
            }
            if (mouseX >= nodesX + 64 && mouseX <= nodesX + 124) {
                selectParentNode();
                return true;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 128 && mouseY <= TAB_H + 142
                && mouseX >= editorX() + 8 && mouseX <= editorX() + 100) {
            JsonObject entry = selectedEntry();
            if (entry != null && entry.has("name")) {
                Minecraft.getInstance().gui.setScreen(new LootItemIdScreen(
                        this, entry.get("name").getAsString()));
                return true;
            }
        }
        if (view == View.FORM) {
            for (Map.Entry<Integer, JsonStructureNode> entry : childRows.entrySet()) {
                if (mouseY >= entry.getKey() - 2 && mouseY <= entry.getKey() + 9) {
                    selectedNode = entry.getValue();
                    syncItemField();
                    status = "已选中子项，可改 ITEM ID 后按 Enter";
                    return true;
                }
            }
        }
        if (view == View.FORM && selectedEntry() != null
                && mouseY >= TAB_H + 132 && mouseY <= TAB_H + 146) {
            int left = editorX() + 8;
            if (mouseX >= left && mouseX <= left + 54) {
                addChildToSelected(false);
                return true;
            }
            if (mouseX >= left + 58 && mouseX <= left + 114) {
                addChildToSelected(true);
                return true;
            }
            if (mouseX >= left + 118 && mouseX <= left + 180) {
                deleteSelectedNode();
                return true;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 162 && mouseY <= TAB_H + 178) {
            int cursor = editorX() + 8;
            int[] widths = {36, 48, 36, 48, 48};
            for (int i = 0; i < widths.length; i++) {
                if (mouseX >= cursor && mouseX <= cursor + widths[i]) {
                    Minecraft.getInstance().gui.setScreen(new LootComplexAddScreen(this, i));
                    return true;
                }
                cursor += widths[i] + 4;
            }
        }
        if (view == View.FORM && mouseY >= TAB_H + 184 && mouseY <= TAB_H + 200) {
            int left = editorX() + 8;
            if (mouseX >= left + 64 && mouseX <= left + 82) {
                complexChildCount = Math.max(1, complexChildCount - 1);
                return true;
            }
            if (mouseX >= left + 86 && mouseX <= left + 104) {
                complexChildCount = Math.min(4, complexChildCount + 1);
                return true;
            }
            if (mouseX >= left + 112 && mouseX <= left + 190) {
                complexTableChild = !complexTableChild;
                return true;
            }
            if (mouseX >= left + 196 && mouseX <= left + 264) {
                complexPoolIndex = (complexPoolIndex + 1) % 4;
                return true;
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
                return true;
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
            if (mouseX >= toolX() + 78 && mouseX <= toolX() + 106) {
                setZoom(zoom - 0.25F);
                return true;
            }
            if (mouseX >= toolX() + 110 && mouseX <= toolX() + 138) {
                setZoom(zoom + 0.25F);
                return true;
            }
            if (mouseX >= toolX() + 144 && mouseX <= toolX() + 172) {
                applyRepair();
                return true;
            }
        }
        if (mouseY >= horizontalBarY() - 2 && mouseY <= horizontalBarY() + 5) {
            horizontalDrag = true;
            updateHorizontalScroll(mouseX);
            return true;
        }
        int sidebarW = sidebarWidth();
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            return true;
        }
        if (sidebarW > 0 && mouseX < ACTIVITY_W + sidebarW) {
            return true;
        }
        int gutterW = Math.round((font.width(String.valueOf(buffer.lineCount())) + 8) * zoom);
        int editorX = editorX();
        int textTop = textTop();
        int line = (int) (((mouseY - textTop) / zoom) / LINE_H) + scrollLine;
        if (line < 0 || line >= buffer.lineCount()) {
            return true;
        }
        int targetX = (int) ((mouseX - editorX - gutterW - 3) / zoom) + font.width(prefix(line));
        int column = 0;
        String text = buffer.line(line);
        while (column < text.length() && font.width(text.substring(0, column + 1)) <= targetX) {
            column++;
        }
        buffer.setCursor(line, column);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (view == View.STRUCTURE && mouseX >= editorX()) {
            structureScroll = Math.max(0, structureScroll - (int) Math.signum(scrollY) * 18);
            return true;
        }
        if (Minecraft.getInstance().hasShiftDown()) {
            scrollColumn = Math.max(0, scrollColumn + (int) Math.signum(scrollY) * 4);
        } else {
            scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                    scrollLine - (int) Math.signum(scrollY) * 3));
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = switch (event.button()) { case 1 -> 0; case 3 -> 1; default -> event.button(); };
        if (horizontalDrag) {
            updateHorizontalScroll(mouseX);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = switch (event.button()) { case 1 -> 0; case 3 -> 1; default -> event.button(); };
        horizontalDrag = false;
        return super.mouseReleased(event);
    }

    private void updateHorizontalScroll(double mouseX) {
        int editorX = editorX();
        int gutterW = Math.round((font.width(String.valueOf(buffer.lineCount())) + 8) * zoom);
        int barX = editorX + gutterW;
        int barW = Math.max(20, width - barX - 4);
        int maxCol = maxColumn();
        int thumbW = thumbWidth(barW, maxCol);
        int travel = Math.max(1, barW - thumbW);
        double ratio = Math.max(0, Math.min(1, (mouseX - barX - thumbW / 2.0) / travel));
        scrollColumn = Math.round((float) (ratio * maxCol));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 1.20.2+ Screen.render paints a background automatically. This screen keeps the
        // 1.20.1 reference ordering (background first, content, then widgets) and thus
        // suppresses the automatic background here.
    }
}
