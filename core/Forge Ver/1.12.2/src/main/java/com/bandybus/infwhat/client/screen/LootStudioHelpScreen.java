package com.bandybus.infwhat.client.screen;

import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;
import org.lwjgl.input.Mouse;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** In-game help for complex loot entries. */
@SideOnly(Side.CLIENT)
public final class LootStudioHelpScreen extends GuiScreen {
    private static final int BG = 0xFF1E1E1E;
    private static final int HEAD = 0xFFFFD700;
    private static final int TEXT = 0xFFD4D4D4;
    private static final int MUTED = 0xFF9A9A9A;
    private static final int LINE_H = 10;

    private final GuiScreen parent;
    private final List<String> lines = new ArrayList<String>();
    private int scroll;

    public LootStudioHelpScreen(GuiScreen parent) {
        this.parent = parent;
        lines.add("## 一、结构");
        lines.add("loot_table 是整张表。pools[] 是独立抽取池，默认 rolls:1。");
        lines.add("entries[] 是池内候选，按 weight 加权选一个。");
        lines.add("entry 类型：item / loot_table / alternatives / group / sequence / empty。");
        lines.add("functions[] 抽中后修改结果；conditions[] 决定是否生效。");
        lines.add("");
        lines.add("## 二、创建条目模板");
        lines.add("详情页底栏 Complex → FORM → ADD ENTRY。");
        lines.add("1.12 只支持 item / loot_table / empty 三种 entry 类型。");
        lines.add("TABLE：引用另一张表；EMPTY：空掉落占权重。");
        lines.add("POOL 设目标池。点击模板后 JSON 插入，结构树自动选中新节点。");
        lines.add("1.16 的 alternatives/group/sequence 在 1.12 不存在，会被原版拒绝。");
        lines.add("");
        lines.add("## 三、编辑已有");
        lines.add("单击复杂行只选中；双击打开 JSON。");
        lines.add("STRUCTURE 点父节点展开/收起，点叶子跳到 JSON。");
        lines.add("FORM 可改 set_count 的 min/max、random_chance 的 chance。");
        lines.add("loot_table 条目的 name 可改成任意已注册掉落表。");
        lines.add("");
        lines.add("## 四、删除");
        lines.add("单击复杂行选中，再点 Delete。");
        lines.add("删除按 pool/entry 索引改 JSON 并保存，不限第一个池。");
        lines.add("");
        lines.add("## 五、常见错误");
        lines.add("1.12 的 entry type 必须写 item/loot_table/empty（不要写 minecraft:item）。");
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
    public void initGui() {
        super.initGui();
        this.buttonList.add(new GuiButton(0, width / 2 - 50, height - 28, 100, 20, "返回编辑器"));
    }

    @Override
    protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) {
            back();
        }
    }

    private void back() {
        mc.displayGuiScreen(parent);
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        Gui.drawRect(0, 0, width, height, BG);
        int y = 12 - scroll;
        for (String raw : lines) {
            if (y > height - 40) {
                break;
            }
            if (raw.startsWith("## ")) {
                fontRenderer.drawStringWithShadow(raw.substring(3), 16, y, HEAD);
                y += LINE_H + 2;
            } else if (raw.isEmpty()) {
                y += LINE_H / 2;
            } else {
                fontRenderer.drawStringWithShadow(clip(raw, width - 32), 16, y, TEXT);
                y += LINE_H;
            }
        }
        fontRenderer.drawStringWithShadow("帮助 · 滚轮翻页 · ESC 返回", 16, height - 40, MUTED);
        super.drawScreen(mouseX, mouseY, partialTicks);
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

    @Override
    public void handleMouseInput() throws IOException {
        super.handleMouseInput();
        int wheel = Mouse.getEventDWheel();
        if (wheel != 0) {
            scroll = Math.max(0, scroll + (wheel < 0 ? 12 : -12));
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) throws IOException {
        if (keyCode == Keyboard.KEY_ESCAPE || keyCode == Keyboard.KEY_RETURN) {
            back();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }
}
