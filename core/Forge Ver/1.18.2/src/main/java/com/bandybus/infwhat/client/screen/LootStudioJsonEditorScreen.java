package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.client.screen.json.JsonRepair;
import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import com.bandybus.infwhat.client.screen.json.JsonTextBuffer;
import com.bandybus.infwhat.client.screen.json.JsonTokenizer;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.entity.EntityType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.chat.TextComponent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Deque;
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

    public LootStudioJsonEditorScreen(EntityType<?> entityType, ResourceLocation tableId, String json) {
        super(new TextComponent("Loot Studio · JSON"));
        this.entityType = entityType;
        this.tableId = tableId;
        this.buffer = new JsonTextBuffer(json == null || json.trim().isEmpty() ? "{}" : json);
        refreshStructure();
        ensureCursorVisible();
    }

    public LootStudioJsonEditorScreen(EntityType<?> entityType, ResourceLocation tableId,
                                      String json, boolean startForm) {
        this(entityType, tableId, json);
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
        Minecraft.getInstance().setScreen(new LootStudioDetailScreen(entityType, tableId));
    }

    private void applyRepair() {
        if (repairSuggestion == null) {
            status = error ? "没有可安全应用的修复" : "JSON 正常，无需修复";
            return;
        }
        buffer.setText(repairSuggestion);
        refreshStructure();
        ensureCursorVisible();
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
        com.bandybus.infwhat.network.ModNetworking.sendLootStudioSaveJson(
                ForgeRegistries.ENTITIES.getKey(entityType).toString(), json);
        buffer.markSaved();
        status = "保存中...";
        error = false;
    }

    @Override
    public void render(PoseStack matrixStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(matrixStack);
        int sidebarW = sidebarWidth();
        int editorX = editorX();
        GuiComponent.fill(matrixStack, 0, 0, width, height, BG);
        GuiComponent.fill(matrixStack, 0, 0, ACTIVITY_W, height, ACTIVITY_BG);
        GuiComponent.fill(matrixStack, ACTIVITY_W, 0, ACTIVITY_W + sidebarW, height, SIDEBAR_BG);
        GuiComponent.fill(matrixStack, editorX, 0, width, TAB_H, TAB_BG);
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
        // Do not snap scrollLine back to the cursor every frame; wheel scrolling
        // must be able to move away from the cursor.

        int gutterW = font.width(String.valueOf(buffer.lineCount())) + 8;
        GuiComponent.fill(matrixStack, editorX, TAB_H, editorX + gutterW, height - STATUS_H, 0xFF1E1E1E);
        List<String> lines = buffer.getLines();
        for (int i = 0; i < visibleLines && scrollLine + i < lines.size(); i++) {
            int lineIndex = scrollLine + i;
            int y = textTop + i * LINE_H;
            if (lineIndex == errorLine) {
                GuiComponent.fill(matrixStack, editorX + gutterW, y - 1, width, y + LINE_H - 1, 0x55F44747);
            }
            if (lineIndex == buffer.getCursorLine()) {
                GuiComponent.fill(matrixStack, editorX + gutterW, y - 1, width, y + LINE_H - 1, CURRENT_LINE);
            }
            String number = String.valueOf(lineIndex + 1);
            font.drawShadow(matrixStack, number, editorX + gutterW - 3 - font.width(number), y, MUTED);
            drawLine(matrixStack, lines.get(lineIndex), editorX + gutterW + 3, y, lineIndex == buffer.getCursorLine());
        }

        drawHeader(matrixStack, toolX(), toolbarY(), 34, "SAVE");
        drawHeader(matrixStack, toolX() + 38, toolbarY(), 34, "BACK");
        drawHeader(matrixStack, toolX() + 78, toolbarY(), 34, "FIX");
        GuiComponent.fill(matrixStack, editorX + gutterW, barY(), width - 4, barY() + 3, 0xFF3A3A3A);
        int maxCol = maxColumn();
        int barW = Math.max(20, width - editorX - gutterW - 4);
        int thumbW = Math.max(16, maxCol == 0 ? barW : barW * 32 / (maxCol + 32));
        int thumbX = editorX + gutterW + (maxCol == 0 ? 0 : (barW - thumbW) * scrollColumn / maxCol);
        GuiComponent.fill(matrixStack, thumbX, barY(), thumbX + thumbW, barY() + 3, 0xFF007ACC);

        int statusY = height - STATUS_H;
        GuiComponent.fill(matrixStack, 0, statusY, width, height, STATUS_BG);
        font.drawShadow(matrixStack, error ? "JSON 错误" : "JSON", 4, statusY + 3, 0xFFFFFFFF);
        font.drawShadow(matrixStack, "Ln " + (buffer.getCursorLine() + 1) + ", Col "
                + (buffer.getCursorColumn() + 1), 64, statusY + 3, 0xFFFFFFFF);
        font.drawShadow(matrixStack, status, width - 4 - font.width(status), statusY + 3, 0xFFFFFFFF);
        super.render(matrixStack, mouseX, mouseY, partialTick);
    }

    private void drawHeader(PoseStack matrixStack, int x, int y, int w, String label) {
        GuiComponent.fill(matrixStack, x, y, x + w, y + 12, 0xFF3A3D41);
        font.drawShadow(matrixStack, label, x + (w - font.width(label)) / 2, y + 3, TEXT);
    }

    private void drawAlternateView(PoseStack matrixStack, int editorX) {
        if (view == View.STRUCTURE) {
            drawStructure(matrixStack, editorX + 4, TAB_H + 6);
        } else {
            int frameX = editorX + 4;
            int frameY = TAB_H + 2;
            int frameW = width - frameX - 4;
            int frameH = height - frameY - STATUS_H - 4;
            GuiComponent.fill(matrixStack, frameX, frameY, frameX + frameW, frameY + frameH, 0xFF202326);
            GuiComponent.fill(matrixStack, frameX, frameY, frameX + frameW, frameY + 18, 0xFF2D2D2D);
            GuiComponent.fill(matrixStack, frameX, frameY, frameX + frameW, frameY + 1, 0xFF3A3D41);
            GuiComponent.fill(matrixStack, frameX, frameY + frameH - 1, frameX + frameW, frameY + frameH, 0xFF3A3D41);
            font.drawShadow(matrixStack, "LOOT FORM", frameX + 8, frameY + 5, 0xFF7FD08A);
            JsonObject module = selectedModule();
            if (module != null) {
                drawModuleCard(matrixStack, module, editorX + 8, TAB_H + 26,
                        selectedNode.path().contains(".conditions["));
                drawTemplatePalette(matrixStack, editorX + 8, TAB_H + 150);
                return;
            }
            JsonObject entry = selectedEntry();
            if (selectedNode == null || entry == null) {
                font.drawShadow(matrixStack, "Select a simple item entry in Structure.",
                        editorX + 8, TAB_H + 26, MUTED);
            } else {
                String type = entry.has("type") ? entry.get("type").getAsString() : "?";
                if ("minecraft:item".equals(type)) {
                    String name = entry.has("name") ? entry.get("name").getAsString() : "?";
                    font.drawShadow(matrixStack, "ITEM CARD", editorX + 8, TAB_H + 26, 0xFFFFFFFF);
                    font.drawShadow(matrixStack, name, editorX + 8, TAB_H + 40, KEY);
                    drawFieldCard(matrixStack, editorX + 8, TAB_H + 58, "WEIGHT", number(entry, "weight", 1));
                    JsonObject count = countFunction(entry);
                    drawFieldCard(matrixStack, editorX + 8, TAB_H + 82, "MIN", count == null ? 1 : number(count, "min", 1));
                    drawFieldCard(matrixStack, editorX + 8, TAB_H + 106, "MAX", count == null ? 1 : number(count, "max", 1));
                    font.drawShadow(matrixStack, "Click - / + to edit; saved as JSON.",
                            editorX + 8, TAB_H + 134, MUTED);
                } else {
                    drawComplexCard(matrixStack, entry, type, editorX + 8, TAB_H + 26);
                }
            }
            drawTemplatePalette(matrixStack, editorX + 8, TAB_H + 150);
        }
    }

    private void drawTemplatePalette(PoseStack matrixStack, int x, int y) {
        font.drawShadow(matrixStack, "ADD COMPLEX", x, y, 0xFFFFD700);
        String[] labels = {"ALT", "GROUP", "SEQ", "TABLE", "EMPTY"};
        int[] widths = {36, 48, 36, 48, 48};
        int cursor = x;
        for (int i = 0; i < labels.length; i++) {
            GuiComponent.fill(matrixStack, cursor, y + 12, cursor + widths[i], y + 26, 0xFF3A3D41);
            font.drawShadow(matrixStack, labels[i], cursor + 5, y + 16, TEXT);
            cursor += widths[i] + 4;
        }
        int controls = y + 34;
        font.drawShadow(matrixStack, "CHILD " + complexChildCount, x, controls + 4, MUTED);
        GuiComponent.fill(matrixStack, x + 64, controls, x + 82, controls + 14, 0xFF3A3D41);
        font.drawShadow(matrixStack, "-", x + 71, controls + 3, TEXT);
        GuiComponent.fill(matrixStack, x + 86, controls, x + 104, controls + 14, 0xFF3A3D41);
        font.drawShadow(matrixStack, "+", x + 93, controls + 3, TEXT);
        GuiComponent.fill(matrixStack, x + 112, controls, x + 190, controls + 14, 0xFF3A3D41);
        font.drawShadow(matrixStack, complexTableChild ? "TYPE TABLE" : "TYPE ITEM", x + 117, controls + 3, TEXT);
        GuiComponent.fill(matrixStack, x + 196, controls, x + 264, controls + 14, 0xFF3A3D41);
        font.drawShadow(matrixStack, "POOL " + complexPoolIndex, x + 201, controls + 3, TEXT);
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
                child.addProperty("type", "minecraft:loot_table");
                child.addProperty("name", "minecraft:entities/pig");
            } else {
                child.addProperty("type", "minecraft:item");
                child.addProperty("name", "minecraft:diamond");
                child.addProperty("weight", 1);
            }
            int index = children.size();
            children.add(child);
            entry.add("children", children);
            buffer.setText(new GsonBuilder().setPrettyPrinting().create().toJson(root));
            refreshStructure();
        ensureCursorVisible();
            selectedNode = findNodeByPath(selectedNode.path() + ".children[" + index + "]");
            status = "已插入子节点";
        } catch (RuntimeException error) {
            status = "插入子节点失败: " + error.getMessage();
        }
    }

    private void addComplexTemplate(int index) {
        String[] types = {"minecraft:alternatives", "minecraft:group", "minecraft:sequence",
                "minecraft:loot_table", "minecraft:empty"};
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
        ensureCursorVisible();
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

    private void drawModuleCard(PoseStack matrixStack, JsonObject module, int x, int y, boolean condition) {
        font.drawShadow(matrixStack, condition ? "CONDITION CARD" : "FUNCTION CARD", x, y, 0xFFFFFFFF);
        String name = module.has(condition ? "condition" : "function")
                ? module.get(condition ? "condition" : "function").getAsString() : "?";
        font.drawShadow(matrixStack, name, x, y + 14, KEY);
        if (module.has("chance")) {
            drawFieldCard(matrixStack, x, y + 58, "CHANCE %",
                    Math.round(module.get("chance").getAsFloat() * 100));
        }
        if (module.has("levels")) {
            font.drawShadow(matrixStack, "levels: " + module.get("levels").getAsInt(), x, y + 58, TEXT);
        }
        if (module.has("count") && module.get("count").isJsonObject()) {
            JsonObject count = module.getAsJsonObject("count");
            drawFieldCard(matrixStack, x, y + 58, "MIN", number(count, "min", 1));
            drawFieldCard(matrixStack, x, y + 82, "MAX", number(count, "max", 1));
        }
        font.drawShadow(matrixStack, "Click - / + to edit; saved as JSON.", x, y + 108, MUTED);
    }

    private void drawComplexCard(PoseStack matrixStack, JsonObject entry, String type, int x, int y) {
        font.drawShadow(matrixStack, "NODE CARD", x, y, 0xFFFFFFFF);
        font.drawShadow(matrixStack, type, x, y + 14, KEY);
        if (entry.has("name")) {
            font.drawShadow(matrixStack, entry.get("name").getAsString(), x, y + 28, STRING);
        }
        JsonArray children = entry.has("children") && entry.get("children").isJsonArray()
                ? entry.getAsJsonArray("children") : new JsonArray();
        font.drawShadow(matrixStack, "children: " + children.size(), x, y + 46, MUTED);
        for (int i = 0; i < Math.min(4, children.size()); i++) {
            JsonElement child = children.get(i);
            String label = "?";
            if (child.isJsonObject()) {
                JsonObject object = child.getAsJsonObject();
                String childType = object.has("type") ? object.get("type").getAsString() : "?";
                String childName = object.has("name") ? object.get("name").getAsString() : "";
                label = childType + (childName.isEmpty() ? "" : " · " + childName);
            }
            font.drawShadow(matrixStack, "• " + label, x + 8, y + 60 + i * 12, TEXT);
        }
        GuiComponent.fill(matrixStack, x, y + 104, x + 54, y + 118, 0xFF3A3D41);
        font.drawShadow(matrixStack, "+ ITEM", x + 6, y + 107, TEXT);
        GuiComponent.fill(matrixStack, x + 58, y + 104, x + 114, y + 118, 0xFF3A3D41);
        font.drawShadow(matrixStack, "+ TABLE", x + 64, y + 107, TEXT);
    }

    private void drawFieldCard(PoseStack matrixStack, int x, int y, String label, int value) {
        GuiComponent.fill(matrixStack, x, y, x + 180, y + 20, 0xFF252526);
        GuiComponent.fill(matrixStack, x, y, x + 2, y + 20, 0xFF007ACC);
        font.drawShadow(matrixStack, label, x + 8, y + 6, MUTED);
        font.drawShadow(matrixStack, String.valueOf(value), x + 76, y + 6, TEXT);
        GuiComponent.fill(matrixStack, x + 112, y + 3, x + 128, y + 17, 0xFF3A3D41);
        font.drawShadow(matrixStack, "-", x + 119, y + 6, TEXT);
        GuiComponent.fill(matrixStack, x + 132, y + 3, x + 148, y + 17, 0xFF3A3D41);
        font.drawShadow(matrixStack, "+", x + 139, y + 6, TEXT);
    }

    private void drawActivityBar(PoseStack matrixStack) {
        String[] labels = {"{}", "[]", "F", "?", "<"};
        for (int i = 0; i < labels.length; i++) {
            int y = 6 + i * 20;
            boolean active = (i == 0 && view == View.JSON)
                    || (i == 1 && view == View.STRUCTURE)
                    || (i == 2 && view == View.FORM);
            if (active) {
                GuiComponent.fill(matrixStack, 0, y - 2, 2, y + 14, 0xFFFFFFFF);
            }
            font.drawShadow(matrixStack, clip(labels[i], ACTIVITY_W - 6), 4, y,
                    active ? 0xFFFFFFFF : 0xFF9A9A9A);
        }
    }

    private void drawStructure(PoseStack matrixStack, int x, int y) {
        font.drawShadow(matrixStack, "STRUCTURE", x, y, MUTED);
        drawNode(matrixStack, structure, x, y + 11, 0);
    }

    private int drawNode(PoseStack matrixStack, JsonStructureNode node, int x, int y, int depth) {
        if (y > height - STATUS_H - 10) {
            return y;
        }
        nodeRows.put(node, y);
        String prefix = node.children().isEmpty() ? "· " : (node.expanded() ? "▾ " : "▸ ");
        int maxWidth = Math.max(24, (view == View.STRUCTURE ? width - x - 12
                : editorX() - x - depth * 6 - 4));
        if (node == selectedNode) {
            GuiComponent.fill(matrixStack, x + depth * 6 - 2, y - 1, width, y + 8, 0x33264F78);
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

    private void drawLine(PoseStack matrixStack, String line, int x, int y, boolean current) {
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
            GuiComponent.fill(matrixStack, cursorX, y - 1, cursorX + 1, y + LINE_H - 1, 0xFFFFFFFF);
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
        ensureCursorVisible();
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
            if (function.has("function") && "minecraft:set_count".equals(function.get("function").getAsString())) {
                return function.has("count") && function.get("count").isJsonObject()
                        ? function.getAsJsonObject("count") : function;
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
        ensureCursorVisible();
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
        ensureCursorVisible();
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
        ensureCursorVisible();
        status = "Undo";
    }

    private void redo() {
        if (redoStack.isEmpty()) {
            return;
        }
        undoStack.push(buffer.getText());
        buffer.setText(redoStack.pop());
        refreshStructure();
        ensureCursorVisible();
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
        ensureCursorVisible();
            status = "Cut selection";
        }
    }

    private void pasteClipboard() {
        String text = Minecraft.getInstance().keyboardHandler.getClipboard();
        if (text != null && !text.isEmpty()) {
            pushUndo();
            buffer.insert(text);
            refreshStructure();
        ensureCursorVisible();
            status = "Pasted";
        }
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        boolean control = (modifiers & 2) != 0;
        boolean shift = (modifiers & 1) != 0;
        if (keyCode == 256) {
            closeEditor();
            return true;
        }
        if (control && keyCode == 83) {
            save();
            return true;
        }
        if (control && keyCode == 67) {
            copySelection();
            return true;
        }
        if (control && keyCode == 88) {
            cutSelection();
            return true;
        }
        if (control && keyCode == 86) {
            pasteClipboard();
            return true;
        }
        if (control && keyCode == 65) {
            buffer.selectAll();
            return true;
        }
        if (control && keyCode == 90) {
            if (shift) {
                redo();
            } else {
                undo();
            }
            return true;
        }
        if (control && keyCode == 89) {
            redo();
            return true;
        }
        switch (keyCode) {
            case 257:
            case 335:
                pushUndo();
                buffer.newline();
                break;
            case 259:
                pushUndo();
                buffer.backspace();
                break;
            case 261:
                pushUndo();
                buffer.delete();
                break;
            case 263:
                buffer.moveLeft(shift);
                break;
            case 262:
                buffer.moveRight(shift);
                break;
            case 265:
                buffer.moveUp(shift);
                break;
            case 264:
                buffer.moveDown(shift);
                break;
            case 268:
                buffer.home(shift);
                break;
            case 269:
                buffer.end(shift);
                break;
            case 258:
                pushUndo();
                buffer.insert("  ");
                break;
            default:
                return super.keyPressed(keyCode, scanCode, modifiers);
        }
        refreshStructure();
        ensureCursorVisible();
        return true;
    }

    @Override
    public boolean charTyped(char codePoint, int modifiers) {
        if (codePoint >= 32 && codePoint != 127) {
            pushUndo();
            buffer.insert(String.valueOf(codePoint));
            refreshStructure();
        ensureCursorVisible();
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
            } else if (mouseY >= 64 && mouseY < 86) {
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
        }
        if (view == View.FORM && mouseY >= TAB_H + 162 && mouseY <= TAB_H + 178) {
            int cursor = editorX() + 8;
            int[] widths = {36, 48, 36, 48, 48};
            for (int i = 0; i < widths.length; i++) {
                if (mouseX >= cursor && mouseX <= cursor + widths[i]) {
                    addComplexTemplate(i);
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
            if (mouseX >= toolX() + 78 && mouseX <= toolX() + 112) {
                applyRepair();
                return true;
            }
        }
        int sidebarW = sidebarWidth();
        if (mouseX >= 0 && mouseX < ACTIVITY_W) {
            if (mouseY >= 64 && mouseY < 86) {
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
        ensureCursorVisible();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (hasShiftDown()) {
            int maxCol = maxColumn();
            scrollColumn = Math.max(0, Math.min(maxCol,
                    scrollColumn - (int) Math.signum(delta) * 4));
        } else {
            scrollLine = Math.max(0, Math.min(Math.max(0, buffer.lineCount() - 1),
                    scrollLine - (int) Math.signum(delta) * 3));
        }
        return true;
    }

    private void ensureCursorVisible() {
        if (font == null) {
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

        int gutterW = font.width(String.valueOf(buffer.lineCount())) + 8;
        int codeX = editorX() + gutterW + 3;
        int visibleWidth = Math.max(1, width - codeX - 8);
        String line = buffer.line(buffer.getCursorLine());
        int cursorColumn = buffer.getCursorColumn();
        if (cursorColumn < scrollColumn) {
            scrollColumn = cursorColumn;
        } else {
            while (scrollColumn < cursorColumn
                    && font.width(line.substring(scrollColumn, cursorColumn)) > visibleWidth) {
                scrollColumn++;
            }
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
