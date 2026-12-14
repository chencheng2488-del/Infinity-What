package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.StorageControllerMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.IHasContainer;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.TranslationTextComponent;

/** Dark instrument-panel screen for the Storage Controller. */
public class StorageControllerScreen extends Screen implements IHasContainer<StorageControllerMenu> {

    private static final int W = 300;
    private static final int H = 190;
    private static final int BG = 0xF00D1520;
    private static final int PANEL = 0xF0162230;
    private static final int BORDER = 0xFF2A4A66;
    private static final int ACCENT = 0xFF39D5FF;
    private static final int PURPLE = 0xFF9C7CFF;
    private static final int TEXT = 0xFFE6F1FF;
    private static final int MUTED = 0xFF8EA4B8;

    private final StorageControllerMenu menu;
    private int left;
    private int top;

    public StorageControllerScreen(StorageControllerMenu menu, PlayerInventory inventory,
                                   ITextComponent title) {
        super(title);
        this.menu = menu;
    }

    @Override
    protected void init() {
        this.left = (this.width - W) / 2;
        this.top = (this.height - H) / 2;
        this.addButton(new PanelButton(left + 14, top + H - 36, 118, 22,
                new TranslationTextComponent("gui.infwhat.storage.scan").getString(), false, () -> {
            if (this.minecraft != null && this.minecraft.gameMode != null) {
                this.minecraft.gameMode.handleInventoryButtonClick(
                        this.menu.containerId, StorageControllerMenu.BUTTON_RESCAN);
            }
        }));
        this.addButton(new PanelButton(left + W - 104, top + H - 36, 90, 22,
                new TranslationTextComponent("gui.done").getString(), true, this::onClose));
    }

    @Override
    public void render(int mouseX, int mouseY, float partialTicks) {
        this.renderBackground();
        AbstractGui.fill(left, top, left + W, top + H, BG);
        AbstractGui.fill(left + 1, top + 1, left + W - 1, top + H - 1, PANEL);
        AbstractGui.fill(left, top, left + W, top + 2, ACCENT);
        AbstractGui.fill(left, top + H - 2, left + W, top + H, ACCENT);
        AbstractGui.fill(left + 12, top + 38, left + W - 12, top + 39, BORDER);
        AbstractGui.fill(left + 12, top + 100, left + W - 12, top + 101, BORDER);

        this.drawString(this.font, this.title.getString(), left + 14, top + 14, TEXT);

        this.drawString(this.font,
                new TranslationTextComponent("gui.infwhat.storage.items").getString(),
                left + 14, top + 50, ACCENT);
        this.drawString(this.font,
                new TranslationTextComponent("gui.infwhat.storage.sources", menu.data().get(0)).getString(),
                left + 30, top + 68, MUTED);
        this.drawString(this.font,
                new TranslationTextComponent("gui.infwhat.storage.types", menu.data().get(1)).getString(),
                left + 150, top + 68, MUTED);

        this.drawString(this.font,
                new TranslationTextComponent("gui.infwhat.storage.fluids").getString(),
                left + 14, top + 112, PURPLE);
        this.drawString(this.font,
                new TranslationTextComponent("gui.infwhat.storage.sources", menu.data().get(3)).getString(),
                left + 30, top + 130, MUTED);
        this.drawString(this.font,
                new TranslationTextComponent("gui.infwhat.storage.types", menu.data().get(4)).getString(),
                left + 150, top + 130, MUTED);

        super.render(mouseX, mouseY, partialTicks);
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

        private PanelButton(int x, int y, int w, int h, String text, boolean accent,
                            Runnable action) {
            super(x, y, w, h, text, button -> action.run());
            this.accent = accent;
        }

        @Override
        public void renderButton(int mouseX, int mouseY, float partialTicks) {
            int x = this.x;
            int y = this.y;
            int w = this.width;
            int h = this.height;
            boolean hover = this.isHovered();
            int fill = hover ? 0xFF1C3042 : 0xFF122534;
            AbstractGui.fill(x, y, x + w, y + h, fill);
            AbstractGui.fill(x, y, x + w, y + 1, hover ? ACCENT : BORDER);
            AbstractGui.fill(x, y + h - 1, x + w, y + h, BORDER);
            AbstractGui.fill(x, y, x + 1, y + h, accent ? ACCENT : BORDER);
            AbstractGui.fill(x + w - 1, y, x + w, y + h, BORDER);
            int color = this.active ? (accent || hover ? TEXT : 0xFFB8C9D9) : 0xFF607585;
            this.drawCenteredString(Minecraft.getInstance().font, this.getMessage(),
                    x + w / 2, y + (h - 8) / 2, color);
        }
    }
}
