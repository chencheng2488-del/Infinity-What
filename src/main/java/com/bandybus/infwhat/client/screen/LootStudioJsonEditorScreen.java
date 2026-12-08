package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import com.bandybus.infwhat.client.screen.json.JsonTextBuffer;
import com.bandybus.infwhat.client.screen.json.JsonTokenizer;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import org.lwjgl.glfw.GLFW;

import java.util.IdentityHashMap;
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
    private final ResourceLocation tableId;
    private final JsonTextBuffer buffer;
    private JsonStructureNode structure;
    private int scrollLine;
    private int scrollColumn;
    private String status = "JSON";
    private boolean error;
    private float zoom = 1.0F;
    private boolean horizontalDrag;
    private View view = View.JSON;
    private final Map<JsonStructureNode, Integer> nodeRows = new IdentityHashMap<>();
    private JsonStructureNode selectedNode;

    private enum View {
        JSON, STRUCTURE, FORM
    }

    public LootStudioJsonEditorScreen(EntityType<?> entityType, ResourceLocation tableId, String json) {
        super(Component.literal("Loot Studio · JSON"));
        this.entityType = entityType;
        this.tableId = tableId;
        this.buffer = new JsonTextBuffer(json == null || json.isBlank() ? "{}" : json);
        refreshStructure();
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

    private void closeEditor() {
        Minecraft.getInstance().setScreen(new LootStudioDetailScreen(entityType));
    }

    private void refreshStructure() {
        structure = JsonStructureNode.build(buffer.getText());
    }

    private void save() {
        String json = buffer.getText();
        try {
            JsonParser.parseString(json);
        } catch (RuntimeException parseError) {
            status = "JSON 错误";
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
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.fill(0, 0, width, height, BG);
        graphics.fill(0, 0, ACTIVITY_W, height, ACTIVITY_BG);
        int sidebarW = sidebarWidth();
        graphics.fill(ACTIVITY_W, 0, ACTIVITY_W + sidebarW, height, SIDEBAR_BG);
        int editorX = editorX();
        int editorY = TAB_H;
        int editorW = width - editorX;
        graphics.fill(editorX, 0, width, TAB_H, TAB_BG);
        graphics.drawString(font, tableId.toString(), editorX + 4, 4, TEXT);
        drawActivityBar(graphics);

        if (sidebarW > 0) {
            graphics.enableScissor(ACTIVITY_W, TAB_H, ACTIVITY_W + sidebarW, height - STATUS_H);
            drawStructure(graphics, ACTIVITY_W + 4, TAB_H + 4);
            graphics.disableScissor();
        }

        if (view != View.JSON) {
            drawAlternateView(graphics, editorX);
            super.render(graphics, mouseX, mouseY, partialTick);
            return;
        }

        int textTop = textTop();
        int lineHeight = Math.max(7, Math.round(LINE_H * zoom));
        int textHeight = height - textTop - STATUS_H - 5;
        int visibleLines = Math.max(1, textHeight / lineHeight);
        if (buffer.getCursorLine() < scrollLine) {
            scrollLine = buffer.getCursorLine();
        } else if (buffer.getCursorLine() >= scrollLine + visibleLines) {
            scrollLine = buffer.getCursorLine() - visibleLines + 1;
        }
        ensureColumnVisible(editorW);

        int gutterW = Math.round((font.width(String.valueOf(buffer.lineCount())) + 8) * zoom);
        graphics.fill(editorX, editorY, editorX + gutterW, height - STATUS_H, 0xFF1E1E1E);
        List<String> lines = buffer.getLines();
        graphics.enableScissor(editorX, editorY, width, height - STATUS_H);
        graphics.pose().pushPose();
        graphics.pose().translate(editorX + gutterW + 3, textTop, 0);
        graphics.pose().scale(zoom, zoom, 1.0F);
        for (int i = 0; i < visibleLines && scrollLine + i < lines.size(); i++) {
            int lineIndex = scrollLine + i;
            int y = i * LINE_H;
            if (lineIndex == buffer.getCursorLine()) {
                graphics.fill(-3, y - 1, Math.round((editorW - gutterW) / zoom), y + LINE_H - 1, CURRENT_LINE);
            }
            String number = String.valueOf(lineIndex + 1);
            graphics.drawString(font, number, -6 - font.width(number), y, MUTED);
            drawLine(graphics, lines.get(lineIndex), 0, y, lineIndex == buffer.getCursorLine());
        }
        graphics.pose().popPose();
        graphics.disableScissor();

        drawHorizontalBar(graphics, editorX, gutterW);
        drawHeaderButton(graphics, toolX(), toolbarY(), 34, "SAVE");
        drawHeaderButton(graphics, toolX() + 38, toolbarY(), 34, "BACK");
        drawHeaderButton(graphics, toolX() + 78, toolbarY(), 28, "A-");
        drawHeaderButton(graphics, toolX() + 110, toolbarY(), 28, "A+");

        int statusY = height - STATUS_H;
        graphics.fill(0, statusY, width, height, STATUS_BG);
        graphics.drawString(font, error ? "JSON 错误" : "JSON", 4, statusY + 3, 0xFFFFFFFF);
        graphics.drawString(font, "Ln " + (buffer.getCursorLine() + 1) + ", Col "
                + (buffer.getCursorColumn() + 1), 64, statusY + 3, 0xFFFFFFFF);
        String zoomText = "Zoom " + Math.round(zoom * 100) + "%";
        graphics.drawString(font, zoomText, width - 8 - font.width(zoomText), statusY + 3, 0xFFFFFFFF);
        graphics.drawString(font, status, width - 108 - font.width(status), statusY + 3, 0xFFFFFFFF);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawHeaderButton(GuiGraphics graphics, int x, int y, int w, String label) {
        graphics.fill(x, y, x + w, y + 12, 0xFF3A3D41);
        graphics.drawString(font, label, x + (w - font.width(label)) / 2, y + 3, 0xFFD4D4D4);
    }

    private void drawHorizontalBar(GuiGraphics graphics, int editorX, int gutterW) {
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

    private void drawAlternateView(GuiGraphics graphics, int editorX) {
        if (view == View.STRUCTURE) {
            graphics.enableScissor(editorX, TAB_H, width, height - STATUS_H);
            drawStructure(graphics, editorX + 4, TAB_H + 6);
            graphics.disableScissor();
        } else {
            graphics.drawString(font, "FORM", editorX + 8, TAB_H + 10, 0xFF7FD08A);
            JsonObject entry = selectedEntry();
            if (selectedNode == null || entry == null) {
                graphics.drawString(font, "Select a simple item entry in Structure.",
                        editorX + 8, TAB_H + 26, MUTED);
            } else {
                String name = entry.has("name") ? entry.get("name").getAsString() : "?";
                graphics.drawString(font, "ITEM CARD", editorX + 8, TAB_H + 26, 0xFFFFFFFF);
                graphics.drawString(font, name, editorX + 8, TAB_H + 40, 0xFF9CDCFE);
                drawFieldCard(graphics, editorX + 8, TAB_H + 58, "WEIGHT", number(entry, "weight", 1));
                JsonObject count = countFunction(entry);
                drawFieldCard(graphics, editorX + 8, TAB_H + 82, "MIN", count == null ? 1 : number(count, "min", 1));
                drawFieldCard(graphics, editorX + 8, TAB_H + 106, "MAX", count == null ? 1 : number(count, "max", 1));
                graphics.drawString(font, "Click - / + to edit; saved as JSON.",
                        editorX + 8, TAB_H + 134, MUTED);
            }
        }
    }

    private void drawFieldCard(GuiGraphics graphics, int x, int y, String label, int value) {
        graphics.fill(x, y, x + 180, y + 20, 0xFF252526);
        graphics.fill(x, y, x + 2, y + 20, 0xFF007ACC);
        graphics.drawString(font, label, x + 8, y + 6, MUTED);
        graphics.drawString(font, String.valueOf(value), x + 76, y + 6, TEXT);
        graphics.fill(x + 112, y + 3, x + 128, y + 17, 0xFF3A3D41);
        graphics.drawString(font, "-", x + 119, y + 6, TEXT);
        graphics.fill(x + 132, y + 3, x + 148, y + 17, 0xFF3A3D41);
        graphics.drawString(font, "+", x + 139, y + 6, TEXT);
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

    private void adjust(String field, int delta) {
        JsonElement root = JsonParser.parseString(buffer.getText());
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

    private void drawActivityBar(GuiGraphics graphics) {
        String[] labels = {"{}", "☰", "▤", "↩"};
        for (int i = 0; i < labels.length; i++) {
            int y = 6 + i * 20;
            boolean active = (i == 0 && view == View.JSON)
                    || (i == 1 && view == View.STRUCTURE)
                    || (i == 2 && view == View.FORM);
            if (active) {
                graphics.fill(0, y - 2, 2, y + 14, 0xFFFFFFFF);
            }
            graphics.drawString(font, labels[i], 7, y, active ? 0xFFFFFFFF : 0xFF9A9A9A);
        }
    }

    private void drawStructure(GuiGraphics graphics, int x, int y) {
        nodeRows.clear();
        graphics.drawString(font, "STRUCTURE", x, y, MUTED);
        drawNode(graphics, structure, x, y + 11, 0);
    }

    private int drawNode(GuiGraphics graphics, JsonStructureNode node, int x, int y, int depth) {
        if (y > height - STATUS_H - 10) {
            return y;
        }
        nodeRows.put(node, y);
        String prefix = node.children().isEmpty() ? "· " : (node.expanded() ? "▾ " : "▸ ");
        int maxWidth = Math.max(24, (view == View.STRUCTURE ? width - x - 12 : SIDEBAR_W - 8 - depth * 6));
        if (node == selectedNode) {
            graphics.fill(x + depth * 6 - 2, y - 1, width, y + 8, 0x33264F78);
        }
        graphics.drawString(font, clip(prefix + node.label(), maxWidth),
                x + depth * 6, y, depth == 0 ? 0xFFFFFFFF : TEXT);
        int nextY = y + 9;
        if (node.expanded()) {
            for (JsonStructureNode child : node.children()) {
                nextY = drawNode(graphics, child, x, nextY, depth + 1);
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

    private void drawLine(GuiGraphics graphics, String line, int x, int y, boolean current) {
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
            graphics.drawString(font, text, drawX + font.width(line.substring(scrollColumn, start)), y, color);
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

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            closeEditor();
            return true;
        }
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && keyCode == GLFW.GLFW_KEY_S) {
            save();
            return true;
        }
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && keyCode == GLFW.GLFW_KEY_EQUAL) {
            setZoom(zoom + 0.25F);
            return true;
        }
        if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0 && keyCode == GLFW.GLFW_KEY_MINUS) {
            setZoom(zoom - 0.25F);
            return true;
        }
        switch (keyCode) {
            case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> buffer.newline();
            case GLFW.GLFW_KEY_BACKSPACE -> buffer.backspace();
            case GLFW.GLFW_KEY_DELETE -> buffer.delete();
            case GLFW.GLFW_KEY_LEFT -> {
                if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
                    scrollColumn = Math.max(0, scrollColumn - 4);
                } else {
                    buffer.moveLeft();
                }
            }
            case GLFW.GLFW_KEY_RIGHT -> {
                if ((modifiers & GLFW.GLFW_MOD_CONTROL) != 0) {
                    scrollColumn += 4;
                } else {
                    buffer.moveRight();
                }
            }
            case GLFW.GLFW_KEY_UP -> buffer.moveUp();
            case GLFW.GLFW_KEY_DOWN -> buffer.moveDown();
            case GLFW.GLFW_KEY_HOME -> buffer.home();
            case GLFW.GLFW_KEY_END -> buffer.end();
            case GLFW.GLFW_KEY_TAB -> buffer.insert("  ");
            default -> {
                return super.keyPressed(keyCode, scanCode, modifiers);
            }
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
            } else if (mouseY >= 70 && mouseY < 92) {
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
            if (mouseX >= toolX() + 78 && mouseX <= toolX() + 106) {
                setZoom(zoom - 0.25F);
                return true;
            }
            if (mouseX >= toolX() + 110 && mouseX <= toolX() + 138) {
                setZoom(zoom + 0.25F);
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
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (hasShiftDown()) {
            scrollColumn = Math.max(0, scrollColumn + (int) Math.signum(delta) * 4);
        } else {
            scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                    scrollLine - (int) Math.signum(delta) * 3));
        }
        return true;
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (horizontalDrag) {
            updateHorizontalScroll(mouseX);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        horizontalDrag = false;
        return super.mouseReleased(mouseX, mouseY, button);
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
}
