package com.bandybus.infwhat.client.screen;

import static net.minecraft.class_332.method_25294;
import com.bandybus.infwhat.client.screen.json.JsonStructureNode;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_2585;
import net.minecraft.class_310;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;

/** Node picker for FORM, so narrow layouts do not need to switch to STRUCTURE. */
public final class LootNodePickerScreen extends class_437 {
    private static final int ROW_H = 12;
    private final LootStudioJsonEditorScreen parent;
    private final List<JsonStructureNode> nodes;
    private final List<Integer> depths = new ArrayList<>();
    private final List<Boolean> lastFlags = new ArrayList<>();
    private int scroll;

    public LootNodePickerScreen(LootStudioJsonEditorScreen parent) {
        super(new class_2585("选择节点"));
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
    protected void method_25426() {
        method_25411(new class_4185(field_22789 / 2 - 40, field_22790 - 26, 80, 20, new class_2585("关闭"), b -> back()));
    }

    private void back() {
        class_310.method_1551().method_1507(parent);
    }

    @Override
    public void method_25394(class_4587 graphics, int mouseX, int mouseY, float partialTick) {
        method_25294(graphics, 0, 0, field_22789, field_22790, 0xFF1E1E1E);
        field_22793.method_1720(graphics, "选择节点 · 点击跳转 · 滚轮翻页", 12, 10, 0xFFFFD700);
        int rows = Math.max(1, (field_22790 - 60) / ROW_H);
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
                method_25294(graphics, 10, y - 2, field_22789 - 10, y + 10, 0xFF256B43);
            }
            field_22793.method_1720(graphics, guide.toString(), 14, y, 0xFF6A6A6A);
            int x = 14 + field_22793.method_1727(guide.toString());
            field_22793.method_1720(graphics, clip(node.label(), field_22789 - x - 20), x, y, 0xFFD4D4D4);
            ancestorLast[depth] = lastFlags.get(i);
        }
        super.method_25394(graphics, mouseX, mouseY, partialTick);
    }

    private String clip(String text, int maxWidth) {
        if (field_22793.method_1727(text) <= maxWidth) {
            return text;
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < text.length(); i++) {
            if (field_22793.method_1727(out.toString() + text.charAt(i)) > maxWidth - field_22793.method_1727("...")) {
                break;
            }
            out.append(text.charAt(i));
        }
        return out.append("...").toString();
    }

    @Override
    public boolean method_25402(double mouseX, double mouseY, int button) {
        if (button == 0 && mouseY >= 28 && mouseY < field_22790 - 30) {
            int rows = Math.max(1, (field_22790 - 60) / ROW_H);
            int first = Math.min(scroll, Math.max(0, nodes.size() - rows));
            int index = first + (int) ((mouseY - 30) / ROW_H);
            if (index >= 0 && index < nodes.size()) {
                parent.selectNodeFromPicker(nodes.get(index));
                class_310.method_1551().method_1507(parent);
                return true;
            }
        }
        return super.method_25402(mouseX, mouseY, button);
    }

    @Override
    public boolean method_25401(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, scroll + (delta < 0 ? 1 : -1));
        return true;
    }

    @Override
    public boolean method_25404(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 || keyCode == 257) {
            back();
            return true;
        }
        return super.method_25404(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean method_25421() {
        return false;
    }
}
