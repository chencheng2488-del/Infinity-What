package com.bandybus.infwhat.client.screen;

import static net.minecraft.class_332.method_25294;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_2585;
import net.minecraft.class_310;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;
import net.minecraft.class_5348;

/** In-game help: how to create/edit/delete complex loot entries. */
public final class LootStudioHelpScreen extends class_437 {
    private static final int BG = 0xFF1E1E1E;
    private static final int HEAD = 0xFFFFD700;
    private static final int TEXT = 0xFFD4D4D4;
    private static final int MUTED = 0xFF9A9A9A;
    private static final int LINE_H = 10;

    private final class_437 parent;
    private final List<String> lines = new ArrayList<>();
    private int scroll;

    public LootStudioHelpScreen(class_437 parent) {
        super(new class_2585("生物掉落表编辑器 · Complex 帮助"));
        this.parent = parent;
        lines.add("## 一、先看懂结构");
        lines.add("loot_table 是整张表。");
        lines.add("pools[] 是独立抽取池，每个池默认 rolls:1。");
        lines.add("entries[] 是池内候选，按 weight 加权选一个。");
        lines.add("entry 可以是 item / loot_table / alternatives / group / sequence / empty。");
        lines.add("functions[] 在抽中后修改结果，例如 set_count、looting_enchant。");
        lines.add("conditions[] 决定条目是否生效，例如 random_chance。");
        lines.add("");
        lines.add("## 二、创建 Complex");
        lines.add("详情页底栏点 Complex → 打开 FORM。");
        lines.add("下方 ADD COMPLEX 选择模板：");
        lines.add("ALT = alternatives，按顺序尝试，第一个成功就停。");
        lines.add("GROUP = group，所有 child 都执行。");
        lines.add("SEQ = sequence，按顺序执行，遇到失败整体失败。");
        lines.add("TABLE = loot_table，引用另一张表。");
        lines.add("EMPTY = empty，空掉落，用来占 weight。");
        lines.add("CHILD 选择生成几个 child；TYPE 选择 child 是 item 还是 table；");
        lines.add("POOL 选择插入到 pools[n]，不存在会自动创建。");
        lines.add("点击模板后，JSON 会插入，结构树自动选中新节点。");
        lines.add("");
        lines.add("## 三、编辑已有 Complex");
        lines.add("详情页单击复杂行：只选中，不会进入。");
        lines.add("双击复杂行：打开 JSON 编辑器并定位。");
        lines.add("也可以在 JSON 编辑器左侧 STRUCTURE 点击节点；");
        lines.add("点叶子节点会跳到 JSON，点父节点会展开/收起。");
        lines.add("FORM 卡片可直接改 set_count 的 min/max、random_chance 的 chance。");
        lines.add("复杂节点的 + ITEM / + TABLE 可以继续加 child。");
        lines.add("");
        lines.add("## 四、删除 Complex");
        lines.add("详情页单击复杂行选中，再点 Delete。");
        lines.add("删除会按 pool/entry 索引从 JSON 移除并保存；");
        lines.add("不再限制只有第一个池可删。");
        lines.add("");
        lines.add("## 五、常见错误");
        lines.add("ALT 第一个 child 没有条件时会永远成功，后面的永远不触发。");
        lines.add("TABLE 的 name 是占位符，必须改成真实 loot table。");
        lines.add("EMPTY 也参与 weight，不是“没有条目”。");
        lines.add("item 缺少 name 时表可能能加载，但不会掉出预期物品。");
        lines.add("括号/引号/缺逗号会让整张表失效；编辑器会标错误行。");
        lines.add("");
        lines.add("## 六、快捷键");
        lines.add("Ctrl+C/X/V/A 复制/剪切/粘贴/全选；Ctrl+Z/Y 撤销/重做；");
        lines.add("Shift+方向键选区；Enter 自动缩进；Ctrl+S 保存。");
        lines.add("");
        lines.add("参考：Minecraft Wiki · Loot table / Item modifier 的字段语义。");
    }

    @Override
    protected void method_25426() {
        method_25411(new class_4185(field_22789 / 2 - 50, field_22790 - 28, 100, 20, new class_2585("返回编辑器"), b -> back()));
    }

    private void back() {
        class_310.method_1551().method_1507(parent);
    }

    @Override
    public void method_25394(class_4587 graphics, int mouseX, int mouseY, float partialTick) {
        method_25294(graphics, 0, 0, field_22789, field_22790, BG);
        int x = 16;
        int y = 12 - scroll;
        int wrap = field_22789 - 36;
        for (String raw : lines) {
            if (y > field_22790 - 40) {
                break;
            }
            if (raw.startsWith("## ")) {
                field_22793.method_1720(graphics, raw.substring(3), x, y, HEAD);
                y += LINE_H + 2;
            } else if (raw.isEmpty()) {
                y += LINE_H / 2;
            } else {
                for (class_5348 part : field_22793.method_1728(new class_2585(raw), wrap)) {
                    if (y > field_22790 - 40) {
                        break;
                    }
                    field_22793.method_27517(graphics, part, x, y, TEXT);
                    y += LINE_H;
                }
            }
        }
        field_22793.method_1720(graphics, "帮助 · 滚轮翻页 · ESC 返回", x, field_22790 - 40, MUTED);
        super.method_25394(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean method_25401(double mouseX, double mouseY, double delta) {
        scroll = Math.max(0, scroll + (delta < 0 ? 12 : -12));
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
