package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.util.StatCollector;

import java.util.ArrayList;
import java.util.List;

/**
 * Loot Studio entity list for 1.7.10. Click a row to open its drops.
 *
 * <p>1.7.10 has no entity render widget in the GUI API, so rows show the table id and the
 * localized entity name instead of a 3D mob preview.</p>
 */
public class LootStudioScreen extends GuiScreen {

    private static final int ROWS = 10;
    private static final int ROW_H = 12;
    private static final int PANEL_W = 260;
    private static final int PANEL_H = 44 + ROWS * ROW_H + 24;

    private final List<String> all = new ArrayList<String>();
    private final List<String> shown = new ArrayList<String>();
    private GuiTextField search;
    private int left;
    private int top;
    private int scroll;

    @Override
    public void initGui() {
        all.clear();
        all.addAll(LootStudioService.listEntities());
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
        search = new GuiTextField(fontRendererObj, left + 6, top + 24, PANEL_W - 12, 16);
        search.setMaxStringLength(64);
        search.setFocused(false);
        filter();
        buttonList.add(new GuiButton(0, left + 6, top + PANEL_H - 22, 56, 16, "Prev"));
        buttonList.add(new GuiButton(1, left + 66, top + PANEL_H - 22, 56, 16, "Next"));
        buttonList.add(new GuiButton(2, left + PANEL_W - 62, top + PANEL_H - 22, 56, 16,
                "Close"));
    }

    private void filter() {
        String query = search == null ? "" : search.getText().trim().toLowerCase();
        shown.clear();
        for (String id : all) {
            if (query.isEmpty() || id.contains(query)) {
                shown.add(id);
            }
        }
        scroll = clamp(scroll, 0, Math.max(0, shown.size() - ROWS));
    }

    private int rowAt(int mouseX, int mouseY) {
        int first = Math.min(scroll, Math.max(0, shown.size() - ROWS));
        int row = (mouseY - (top + 44)) / ROW_H;
        if (row < 0 || row >= ROWS || mouseX < left + 4 || mouseX >= left + PANEL_W - 4) {
            return -1;
        }
        int index = first + row;
        return index < shown.size() ? index : -1;
    }

    @Override
    public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        drawRect(left, top, left + PANEL_W, top + PANEL_H, 0xE012171A);
        drawRect(left, top, left + PANEL_W, top + 1, 0xFF070B0E);
        drawRect(left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0xFF070B0E);
        fontRendererObj.drawStringWithShadow(StatCollector.translateToLocal(
                "screen.infwhat.loot_studio.title"), left + 8, top + 6, 0xFF7FD08A);
        String count = shown.size() + " " + StatCollector.translateToLocal(
                "gui.infwhat.loot.entities");
        fontRendererObj.drawString(count, left + PANEL_W - 8 - fontRendererObj.getStringWidth(count),
                top + 6, 0xFF7A8A92);
        fontRendererObj.drawString(StatCollector.translateToLocal(
                "gui.infwhat.loot.list_hint"), left + 8, top + 15, 0xFF7A8A92);
        search.drawTextBox();

        int first = Math.min(scroll, Math.max(0, shown.size() - ROWS));
        for (int i = 0; i < ROWS; i++) {
            int index = first + i;
            if (index >= shown.size()) {
                break;
            }
            int y = top + 44 + i * ROW_H;
            if (index == rowAt(mouseX, mouseY)) {
                drawRect(left + 4, y - 1, left + PANEL_W - 4, y + ROW_H - 1, 0x55306A45);
            }
            fontRendererObj.drawString(shown.get(index), left + 10, y, 0xFFF0F5F7);
        }
        if (shown.isEmpty()) {
            fontRendererObj.drawString(StatCollector.translateToLocal(
                    "gui.infwhat.loot.empty_list"), left + 10, top + 44, 0xFF7A8A92);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    @Override
    public void updateScreen() {
        super.updateScreen();
        if (search != null) {
            search.updateCursorCounter();
        }
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            scroll = clamp(scroll - ROWS, 0, Math.max(0, shown.size() - ROWS));
        } else if (button.id == 1) {
            scroll = clamp(scroll + ROWS, 0, Math.max(0, shown.size() - ROWS));
        } else if (button.id == 2) {
            mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void keyTyped(char typedChar, int keyCode) {
        if (keyCode == 1) {
            mc.displayGuiScreen(null);
            return;
        }
        if (search != null && search.textboxKeyTyped(typedChar, keyCode)) {
            filter();
            return;
        }
        super.keyTyped(typedChar, keyCode);
    }

    @Override
    protected void mouseClicked(int mouseX, int mouseY, int button) {
        if (search != null && mouseX >= left + 6 && mouseX < left + PANEL_W - 6
                && mouseY >= top + 24 && mouseY < top + 40) {
            search.mouseClicked(mouseX, mouseY, button);
            search.setFocused(true);
            return;
        }
        if (search != null) {
            search.setFocused(false);
        }
        int index = rowAt(mouseX, mouseY);
        if (index >= 0) {
            mc.displayGuiScreen(new LootStudioDetailScreen(shown.get(index)));
            return;
        }
        super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }
}
