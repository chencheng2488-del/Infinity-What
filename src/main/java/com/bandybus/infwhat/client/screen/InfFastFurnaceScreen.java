package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Paged B2 furnace screen with bulk output take buttons. */
public class InfFastFurnaceScreen extends AbstractContainerScreen<InfFastFurnaceMenu> {
    private Button inputPrev;
    private Button inputNext;
    private Button outputPrev;
    private Button outputNext;

    public InfFastFurnaceScreen(InfFastFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 280;
        this.imageHeight = 180;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_xp"),
                button -> ModNetworking.sendFastFurnaceTakeXp())
                .bounds(leftPos + 146, topPos + 20, 54, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_one"),
                button -> ModNetworking.sendFastFurnaceTakeOutputs(0))
                .bounds(leftPos + 208, topPos + 18, 66, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_stack"),
                button -> ModNetworking.sendFastFurnaceTakeOutputs(1))
                .bounds(leftPos + 208, topPos + 40, 66, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_all"),
                button -> ModNetworking.sendFastFurnaceTakeOutputs(2))
                .bounds(leftPos + 208, topPos + 62, 66, 18).build());
        inputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendFastFurnacePage(true, menu.getInputPage() - 1))
                .bounds(leftPos + 8, topPos + 74, 18, 12).build());
        inputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(true, menu.getInputPage() + 1))
                .bounds(leftPos + 54, topPos + 74, 18, 12).build());
        outputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() - 1))
                .bounds(leftPos + 92, topPos + 74, 18, 12).build());
        outputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() + 1))
                .bounds(leftPos + 136, topPos + 74, 18, 12).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF20252E);
        drawBorder(graphics, 0xFF4E5A6E);
        drawSlotGrid(graphics, 8, 18, 3, 3);
        drawSlotGrid(graphics, 92, 18, 3, 3);
        drawSlotGrid(graphics, 8, 102, 9, 3);
        drawSlotGrid(graphics, 8, 158, 9, 1);
    }

    private void drawBorder(GuiGraphics graphics, int color) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + 1, color);
        graphics.fill(leftPos, topPos + imageHeight - 1, leftPos + imageWidth,
                topPos + imageHeight, color);
        graphics.fill(leftPos, topPos, leftPos + 1, topPos + imageHeight, color);
        graphics.fill(leftPos + imageWidth - 1, topPos, leftPos + imageWidth,
                topPos + imageHeight, color);
    }

    private void drawSlotGrid(GuiGraphics graphics, int x, int y, int columns, int rows) {
        for (int row = 0; row < rows; row++) {
            for (int col = 0; col < columns; col++) {
                int slotX = leftPos + x + col * 18;
                int slotY = topPos + y + row * 18;
                graphics.fill(slotX - 1, slotY - 1, slotX + 17, slotY + 17, 0xFF0B0F14);
                graphics.fill(slotX, slotY, slotX + 16, slotY + 16, 0xFF353D4B);
            }
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 8, 6, 0xFFF3F6FB, false);
        graphics.drawString(this.font, Component.translatable("container.inventory"),
                8, 90, 0xFFC4CDDB, false);
        graphics.drawString(this.font,
                Component.literal("XP: " + menu.getStoredExperiencePoints()),
                148, 44, 0xFFFFD36A, false);
        graphics.drawString(this.font,
                Component.literal((menu.getInputPage() + 1) + "/" + menu.getInputPageCount()),
                32, 76, 0xFFF3F6FB, false);
        graphics.drawString(this.font,
                Component.literal((menu.getOutputPage() + 1) + "/" + menu.getOutputPageCount()),
                114, 76, 0xFFF3F6FB, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        inputPrev.active = menu.getInputPage() > 0;
        inputNext.active = menu.getInputPage() + 1 < menu.getInputPageCount();
        outputPrev.active = menu.getOutputPage() > 0;
        outputNext.active = menu.getOutputPage() + 1 < menu.getOutputPageCount();
        super.render(graphics, mouseX, mouseY, partialTick);
    }

}
