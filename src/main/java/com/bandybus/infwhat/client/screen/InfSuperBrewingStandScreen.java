package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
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
    protected void init() {
        super.init();
        if (menu.getBlockEntity().tier() >= 2) {
            for (int i = 0; i < 3; i++) {
                int target = i;
                addRenderableWidget(Button.builder(Component.literal(i == 0 ? "N" : i == 1 ? "S" : "L"),
                        button -> ModNetworking.sendSuperBrewingTransform(target))
                        .bounds(leftPos + 104, topPos + 18 + i * 18, 28, 16).build());
            }
        }
        if (menu.getBlockEntity().tier() >= 3) {
            addRenderableWidget(Button.builder(Component.literal("Mix"),
                    button -> ModNetworking.sendSuperBrewingMix())
                    .bounds(leftPos + 8, topPos + 55, 40, 16).build());
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF24272E);
        graphics.fill(leftPos + 6, topPos + 82, leftPos + 170, topPos + 160, 0xFF313640);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int tier = menu.getBlockEntity().tier();
        String key = tier >= 3 ? "gui.infwhat.super_brewing.tier3_note"
                : tier == 2 ? "gui.infwhat.super_brewing.tier2_note"
                : "gui.infwhat.super_brewing.note";
        graphics.drawString(this.font, Component.translatable(key),
                leftPos + 8, topPos + (tier >= 3 ? 76 : 66), 0xFFA0A0A0);
    }
}
