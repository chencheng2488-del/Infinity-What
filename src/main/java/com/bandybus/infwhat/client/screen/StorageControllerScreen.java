package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.StorageControllerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Dark instrument-panel screen for the Storage Controller. */
public class StorageControllerScreen extends Screen implements MenuAccess<StorageControllerMenu> {

    private static final int W = 300;
    private static final int H = 190;
    private static final int BG = 0xF00D1520;
    private static final int PANEL = 0xF0162230;
    private static final int HEADER = 0xFF0B1A2A;
    private static final int BORDER = 0xFF2A4A66;
    private static final int ACCENT = 0xFF39D5FF;
    private static final int PURPLE = 0xFF9C7CFF;
    private static final int TEXT = 0xFFE6F1FF;
    private static final int MUTED = 0xFF8EA4B8;

    private final StorageControllerMenu menu;
    private int left;
    private int top;

    public StorageControllerScreen(StorageControllerMenu menu, Inventory inventory, Component title) {
        super(title);
        this.menu = menu;
    }

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = (this.height - H) / 2;
        this.addRenderableWidget(new PanelButton(left + 14, top + H - 36, 118, 22,
                Component.translatable("gui.infwhat.storage.scan"), false, () ->
                this.minecraft.gameMode.handleInventoryButtonClick(
                        this.menu.containerId, StorageControllerMenu.BUTTON_RESCAN)));
        this.addRenderableWidget(new PanelButton(left + W - 104, top + H - 36, 90, 22,
                Component.translatable("gui.done"), true, this::onClose));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + W, top + H, BG);
        graphics.fill(left + 1, top + 1, left + W - 1, top + H - 1, PANEL);
        graphics.fill(left, top, left + W, top + 2, ACCENT);
        graphics.fill(left, top + H - 2, left + W, top + H, ACCENT);
        graphics.fill(left + 12, top + 38, left + W - 12, top + 39, BORDER);
        graphics.fill(left + 12, top + 100, left + W - 12, top + 101, BORDER);

        graphics.text(this.font, this.title, left + 14, top + 14, TEXT, false);

        graphics.text(this.font, Component.translatable("gui.infwhat.storage.items"),
                left + 14, top + 50, ACCENT, false);
        graphics.text(this.font, Component.translatable("gui.infwhat.storage.sources",
                        menu.data().get(0)), left + 30, top + 68, MUTED, false);
        graphics.text(this.font, Component.translatable("gui.infwhat.storage.types",
                        menu.data().get(1)), left + 150, top + 68, MUTED, false);

        graphics.text(this.font, Component.translatable("gui.infwhat.storage.fluids"),
                left + 14, top + 112, PURPLE, false);
        graphics.text(this.font, Component.translatable("gui.infwhat.storage.sources",
                        menu.data().get(3)), left + 30, top + 130, MUTED, false);
        graphics.text(this.font, Component.translatable("gui.infwhat.storage.types",
                        menu.data().get(4)), left + 150, top + 130, MUTED, false);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public StorageControllerMenu getMenu() {
        return menu;
    }

    private static final class PanelButton extends Button {
        private final boolean accent;

        private PanelButton(int x, int y, int w, int h, Component text, boolean accent,
                            Runnable action) {
            super(x, y, w, h, text, b -> action.run(), DEFAULT_NARRATION);
            this.accent = accent;
        }

        @Override
        protected void extractContents(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
            int x = getX();
            int y = getY();
            int w = getWidth();
            int h = getHeight();
            boolean hover = isHovered || isFocused();
            int fill = hover ? 0xFF1C3042 : 0xFF122534;
            graphics.fill(x, y, x + w, y + h, fill);
            graphics.fill(x, y, x + w, y + 1, hover ? ACCENT : BORDER);
            graphics.fill(x, y + h - 1, x + w, y + h, BORDER);
            graphics.fill(x, y, x + 1, y + h, accent ? ACCENT : BORDER);
            graphics.fill(x + w - 1, y, x + w, y + h, BORDER);
            int color = active ? (accent || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            graphics.centeredText(Minecraft.getInstance().font, getMessage(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 1.20.2+ Screen.render paints a background automatically. This screen keeps the
        // 1.20.1 reference ordering (background first, content, then widgets) and thus
        // suppresses the automatic background here.
    }
}
