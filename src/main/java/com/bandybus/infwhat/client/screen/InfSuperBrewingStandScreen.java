package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Minimal initial B4 tier-1 screen. */
public class InfSuperBrewingStandScreen extends AbstractContainerScreen<InfSuperBrewingStandMenu> {
    public InfSuperBrewingStandScreen(InfSuperBrewingStandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF24272E);
        graphics.fill(leftPos + 6, topPos + 82, leftPos + 170, topPos + 160, 0xFF313640);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, Component.translatable("gui.infwhat.super_brewing.note"),
                leftPos + 8, topPos + 62, 0xFFA0A0A0);
    }
}
