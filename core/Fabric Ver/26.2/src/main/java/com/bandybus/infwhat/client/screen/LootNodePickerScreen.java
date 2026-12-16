package com.bandybus.infwhat.client.screen;

import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;

import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Node picker for FORM, so narrow layouts do not need to switch to STRUCTURE. */
public final class LootNodePickerScreen extends Screen {
    private static final int ROW_H = 12;
    private final LootStudioJsonEditorScreen parent;
    private final List<JsonStructureNode> nodes;
    private final List<Integer> depths = new ArrayList<>();
    private final List<Boolean> lastFlags = new ArrayList<>();
    private int scroll;

    public LootNodePickerScreen(LootStudioJsonEditorScreen parent) {
        super(Component.literal("选择节点"));
        this.parent = parent;
        this.nodes = parent.allNodes();
        for (JsonStructureNode node : nodes) {
            depths.add(depthOf(node.path()));
        }
        for (int i = 0; i < nodes.size(); i++) {
            boolean last = true;
            for (int j = i + 1; j < nodes.size(); j++) {
                if (depths.get(j) < depths.get(i)) {
                    break;
                }
                if (depths.get(j).equals(depths.get(i))) {
                    last = false;
                    break;
                }
            }
            lastFlags.add(last);
        }
    }

    private static int depthOf(String path) {
        int depth = 0;
        for (int i = 0; i < path.length(); i++) {
            if (path.charAt(i) == '.') {
                depth++;
            }
        }
        return depth;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("关闭"), b -> back())
                .bounds(width / 2 - 40, height - 26, 80, 20).build());
    }

    private void back() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xFF1E1E1E);
        graphics.text(font, "选择节点 · 点击跳转 · 滚轮翻页", 12, 10, 0xFFFFD700);
        int rows = Math.max(1, (height - 60) / ROW_H);
        int first = Math.min(scroll, Math.max(0, nodes.size() - rows));
        boolean[] ancestorLast = new boolean[32];
        for (int i = first; i < Math.min(nodes.size(), first + rows); i++) {
            int y = 30 + (i - first) * ROW_H;
            JsonStructureNode node = nodes.get(i);
            int depth = Math.min(31, depths.get(i));
            StringBuilder guide = new StringBuilder();
            if (depth > 0) {
                for (int a = 0; a < depth; a++) {
                    guide.append(ancestorLast[a] ? "   " : "│  ");
                }
                guide.append(lastFlags.get(i) ? "└─ " : "├─ ");
            }
            if (node == parent.selectedNodeForPicker()) {
                graphics.fill(10, y - 2, width - 10, y + 10, 0xFF256B43);
            }
            graphics.text(font, guide.toString(), 14, y, 0xFF6A6A6A);
            int x = 14 + font.width(guide.toString());
            graphics.text(font, clip(node.label(), width - x - 20), x, y, 0xFFD4D4D4);
            ancestorLast[depth] = lastFlags.get(i);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mouseX = event.x();
        double mouseY = event.y();
        int button = switch (event.button()) { case 1 -> 0; case 3 -> 1; default -> event.button(); };
        if (button == 0 && mouseY >= 28 && mouseY < height - 30) {
            int rows = Math.max(1, (height - 60) / ROW_H);
            int first = Math.min(scroll, Math.max(0, nodes.size() - rows));
            int index = first + (int) ((mouseY - 30) / ROW_H);
            if (index >= 0 && index < nodes.size()) {
                parent.selectNodeFromPicker(nodes.get(index));
                Minecraft.getInstance().gui.setScreen(parent);
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll + (scrollY < 0 ? 1 : -1));
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int scanCode = event.scancode();
        int modifiers = event.modifiers();
        if (keyCode == 256 || keyCode == 257) {
            back();
            return true;
        }
        return super.keyPressed(event);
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
