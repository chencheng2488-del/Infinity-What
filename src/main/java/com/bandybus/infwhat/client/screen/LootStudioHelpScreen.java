package com.bandybus.infwhat.client.screen;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.util.text.StringTextComponent;

import java.util.ArrayList;
import java.util.List;

/** 1.16 in-game help for complex loot entries. */
public final class LootStudioHelpScreen extends Screen {
    private static final int BG = 0xFF1E1E1E;
    private static final int HEAD = 0xFFFFD700;
    private static final int TEXT = 0xFFD4D4D4;
    private static final int MUTED = 0xFF9A9A9A;
    private static final int LINE_H = 10;

    private final Screen parent;
    private final List<String> lines = new ArrayList<String>();
    private int scroll;

    public LootStudioHelpScreen(Screen parent) {
        super(new StringTextComponent("Loot Studio · Complex 帮助"));
        this.parent = parent;
        lines.add("## 一、结构");
        lines.add("loot_table 是整张表。pools[] 是独立抽取池，默认 rolls:1。");
        lines.add("entries[] 是池内候选，按 weight 加权选一个。");
        lines.add("entry 类型：item / loot_table / alternatives / group / sequence / empty。");
        lines.add("functions[] 抽中后修改结果；conditions[] 决定是否生效。");
        lines.add("");
        lines.add("## 二、创建 Complex");
        lines.add("详情页底栏 Complex → FORM → ADD COMPLEX。");
        lines.add("ALT：顺序尝试，第一个成功就停。");
        lines.add("GROUP：所有 child 都执行。");
        lines.add("SEQ：按顺序执行，遇失败整体失败。");
        lines.add("TABLE：引用另一张表；EMPTY：空掉落占权重。");
        lines.add("CHILD 设 child 数；TYPE 设 item/table；POOL 设目标池。");
        lines.add("点击模板后 JSON 插入，结构树自动选中新节点。");
        lines.add("");
        lines.add("## 三、编辑已有");
        lines.add("单击复杂行只选中；双击打开 JSON。");
        lines.add("STRUCTURE 点父节点展开/收起，点叶子跳到 JSON。");
        lines.add("FORM 可改 set_count 的 min/max、random_chance 的 chance。");
        lines.add("复杂节点可用 + ITEM / + TABLE 继续加 child。");
        lines.add("");
        lines.add("## 四、删除");
        lines.add("单击复杂行选中，再点 Delete。");
        lines.add("删除按 pool/entry 索引改 JSON 并保存，不限第一个池。");
        lines.add("");
        lines.add("## 五、常见错误");
        lines.add("ALT 第一个 child 无条件时，后面永远不触发。");
        lines.add("TABLE 的 name 是占位符，必须改成真实表。");
        lines.add("EMPTY 也参与 weight；item 缺 name 不会掉预期物品。");
        lines.add("括号/引号/缺逗号会让整张表失效，编辑器会标错误行。");
        lines.add("");
        lines.add("## 六、快捷键");
        lines.add("Ctrl+C/X/V/A；Ctrl+Z/Y；Shift+方向键选区；Enter 缩进；Ctrl+S 保存。");
        lines.add("");
        lines.add("参考：Minecraft Wiki · Loot table 的字段语义。");
    }

    @Override
    protected void init() {
        addButton(new Button(width / 2 - 50, height - 28, 100, 20,
                new StringTextComponent("返回编辑器"), button -> back()));
    }

    private void back() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTick) {
        AbstractGui.fill(matrixStack, 0, 0, width, height, BG);
        int y = 12 - scroll;
        for (String raw : lines) {
            if (y > height - 40) {
                break;
            }
            if (raw.startsWith("## ")) {
                font.drawShadow(matrixStack, raw.substring(3), 16, y, HEAD);
                y += LINE_H + 2;
            } else if (raw.isEmpty()) {
                y += LINE_H / 2;
            } else {
                font.drawShadow(matrixStack, clip(raw, width - 32), 16, y, TEXT);
                y += LINE_H;
            }
        }
        font.drawShadow(matrixStack, "帮助 · 滚轮翻页 · ESC 返回", 16, height - 40, MUTED);
        super.render(matrixStack, mouseX, mouseY, partialTick);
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
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, scroll + (delta < 0 ? 12 : -12));
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256 || keyCode == 257) {
            back();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
