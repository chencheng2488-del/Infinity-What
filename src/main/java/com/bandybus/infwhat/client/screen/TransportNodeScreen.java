package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.TransportNodeMenu;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.gui.screen.inventory.ContainerScreen;
import net.minecraft.client.gui.widget.button.Button;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.util.text.ITextComponent;
import net.minecraft.util.text.StringTextComponent;

/** Minimal 1.16.5 Transport Node screen: radius, reverse and rescan buttons. */
public class TransportNodeScreen extends ContainerScreen<TransportNodeMenu> {

    private static final int GUI_WIDTH = 180;
    private static final int GUI_HEIGHT = 120;

    public TransportNodeScreen(TransportNodeMenu menu, PlayerInventory inventory, ITextComponent title) {
        super(menu, inventory, title);
        this.imageWidth = GUI_WIDTH;
        this.imageHeight = GUI_HEIGHT;
    }

    @Override
    protected void init() {
        super.init();
        int left = this.leftPos;
        int top = this.topPos;
        this.addButton(new Button(left + 10, top + 26, 35, 20,
                new StringTextComponent("-"), b -> click(0)));
        this.addButton(new Button(left + 50, top + 26, 35, 20,
                new StringTextComponent("+"), b -> click(1)));
        this.addButton(new Button(left + 10, top + 52, 80, 20,
                new StringTextComponent("反转"), b -> click(2)));
        this.addButton(new Button(left + 95, top + 52, 75, 20,
                new StringTextComponent("重扫"), b -> click(3)));
        this.addButton(new Button(left + 35, top + 84, 110, 20,
                new StringTextComponent("关闭"), b -> this.onClose()));
    }

    private void click(int id) {
        if (this.minecraft != null && this.minecraft.gameMode != null) {
            this.minecraft.gameMode.handleInventoryButtonClick(this.menu.containerId, id);
        }
    }

    @Override
    protected void renderBg(MatrixStack pose, float partialTick, int mouseX, int mouseY) {
        this.fillGradient(pose, this.leftPos, this.topPos,
                this.leftPos + this.imageWidth, this.topPos + this.imageHeight,
                0xC0101010, 0xD0101010);
    }

    @Override
    protected void renderLabels(MatrixStack pose, int mouseX, int mouseY) {
        this.font.draw(pose, this.title, 8, 8, 0xFFFFFF);
        this.font.draw(pose, "范围/反转/重扫", 8, 78, 0xAAAAAA);
    }
}
