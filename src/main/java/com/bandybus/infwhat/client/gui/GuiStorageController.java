package com.bandybus.infwhat.client.gui;

import com.bandybus.infwhat.container.StorageControllerContainer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.inventory.GuiContainer;
import net.minecraft.util.StatCollector;
import net.minecraft.entity.player.InventoryPlayer;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

import java.io.IOException;

/** Dark instrument-panel screen for the Storage Controller (1.12.2 port). */
@SideOnly(Side.CLIENT)
public class GuiStorageController extends GuiContainer {

    private static final int W = 300;
    private static final int H = 190;
    private static final int BG = 0xFF0D1520;
    private static final int PANEL = 0xFF162230;
    private static final int BORDER = 0xFF2A4A66;
    private static final int ACCENT = 0xFF39D5FF;
    private static final int PURPLE = 0xFF9C7CFF;
    private static final int TEXT = 0xFFE6F1FF;
    private static final int MUTED = 0xFF8EA4B8;

    private final StorageControllerContainer container;

    public GuiStorageController(StorageControllerContainer container, InventoryPlayer inventory) {
        super(container);
        this.container = container;
        this.xSize = W;
        this.ySize = H;
    }

    @Override
    public void initGui() {
        super.initGui();
        this.buttonList.add(new PanelButton(0, guiLeft + 14, guiTop + H - 36, 118, 22,
                StatCollector.translateToLocalFormatted("gui.infwhat.storage.scan"), false));
        this.buttonList.add(new PanelButton(1, guiLeft + W - 104, guiTop + H - 36, 90, 22,
                StatCollector.translateToLocalFormatted("gui.done"), true));
    }

    @Override
    protected void actionPerformed(GuiButton button) {
        if (button.id == 0) {
            if (this.mc != null && this.mc.playerController != null) {
                this.mc.playerController.sendEnchantPacket(this.inventorySlots.windowId, 0);
            }
        } else if (button.id == 1) {
            this.mc.displayGuiScreen(null);
        }
    }

    @Override
    protected void drawGuiContainerBackgroundLayer(float partialTicks, int mouseX, int mouseY) {
        int left = guiLeft;
        int top = guiTop;
        drawRect(left, top, left + W, top + H, BG);
        drawRect(left + 1, top + 1, left + W - 1, top + H - 1, PANEL);
        drawRect(left, top, left + W, top + 2, ACCENT);
        drawRect(left, top + H - 2, left + W, top + H, ACCENT);
        drawRect(left + 12, top + 38, left + W - 12, top + 39, BORDER);
        drawRect(left + 12, top + 100, left + W - 12, top + 101, BORDER);
    }

    @Override
    protected void drawGuiContainerForegroundLayer(int mouseX, int mouseY) {
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("screen.infwhat.storage_controller"), 14, 14, TEXT);

        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.infwhat.storage.items"), 14, 50, ACCENT);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.infwhat.storage.sources", container.getData(0)),
                30, 68, MUTED);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.infwhat.storage.types", container.getData(1)),
                150, 68, MUTED);

        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.infwhat.storage.fluids"), 14, 112, PURPLE);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.infwhat.storage.sources", container.getData(3)),
                30, 130, MUTED);
        fontRendererObj.drawString(StatCollector.translateToLocalFormatted("gui.infwhat.storage.types", container.getData(4)),
                150, 130, MUTED);
    }

    @Override
    public boolean doesGuiPauseGame() {
        return false;
    }

    private static final class PanelButton extends GuiButton {
        private final boolean accent;

        private PanelButton(int id, int x, int y, int w, int h, String text, boolean accent) {
            super(id, x, y, w, h, text);
            this.accent = accent;
        }

        @Override
        public void drawButton(Minecraft mc, int mouseX, int mouseY) {
            if (!this.visible) {
                return;
            }
            int x = this.xPosition;
            int y = this.yPosition;
            int w = this.width;
            int h = this.height;
            boolean hover = mouseX >= x && mouseY >= y && mouseX < x + w && mouseY < y + h;
            int fill = hover ? 0xFF1C3042 : 0xFF122534;
            Gui.drawRect(x, y, x + w, y + h, fill);
            Gui.drawRect(x, y, x + w, y + 1, hover ? ACCENT : BORDER);
            Gui.drawRect(x, y + h - 1, x + w, y + h, BORDER);
            Gui.drawRect(x, y, x + 1, y + h, accent ? ACCENT : BORDER);
            Gui.drawRect(x + w - 1, y, x + w, y + h, BORDER);
            int color = this.enabled ? (accent || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            mc.fontRendererObj.drawString(this.displayString,
                    x + (w - mc.fontRendererObj.getStringWidth(this.displayString)) / 2,
                    y + (h - 8) / 2, color);
        }
    }
}
