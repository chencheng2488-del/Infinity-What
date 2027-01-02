package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/** B3 screen with visible-page progress and seed/output page controls. */
public class InfBotanyChamberScreen extends AbstractContainerScreen<InfBotanyChamberMenu> {
    private Button inputPrev;
    private Button inputNext;
    private Button outputPrev;
    private Button outputNext;

    public InfBotanyChamberScreen(InfBotanyChamberMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 280;
        this.imageHeight = 184;
    }

    @Override
    protected void init() {
        super.init();
        inputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendBotanyPage(true, menu.getInputPage() - 1))
                .bounds(leftPos + 30, topPos + 74, 16, 12).build());
        inputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendBotanyPage(true, menu.getInputPage() + 1))
                .bounds(leftPos + 74, topPos + 74, 16, 12).build());
        outputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendBotanyPage(false, menu.getOutputPage() - 1))
                .bounds(leftPos + 120, topPos + 74, 16, 12).build());
        outputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendBotanyPage(false, menu.getOutputPage() + 1))
                .bounds(leftPos + 156, topPos + 74, 16, 12).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_one"),
                button -> ModNetworking.sendBotanyTakeOutputs(0))
                .bounds(leftPos + 208, topPos + 18, 66, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_stack"),
                button -> ModNetworking.sendBotanyTakeOutputs(1))
                .bounds(leftPos + 208, topPos + 40, 66, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_all"),
                button -> ModNetworking.sendBotanyTakeOutputs(2))
                .bounds(leftPos + 208, topPos + 62, 66, 18).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF1A2620);
        drawBorder(graphics, 0xFF435A4B);
        drawSlotGrid(graphics, 8, 18, 3, 3);
        drawSlotGrid(graphics, 62, 18, 3, 3);
        drawSlotGrid(graphics, 8, 76, 1, 1);
        drawSlotGrid(graphics, 8, 102, 9, 3);
        drawSlotGrid(graphics, 8, 160, 9, 1);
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
        graphics.drawString(this.font, this.title, 8, 6, 0xFFF2F7F2, false);
        graphics.drawString(this.font, Component.translatable("container.inventory"),
                174, 88, 0xFFBED2C5, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        inputPrev.active = menu.getInputPage() > 0;
        inputNext.active = menu.getInputPage() + 1 < menu.getInputPageCount();
        outputPrev.active = menu.getOutputPage() > 0;
        outputNext.active = menu.getOutputPage() + 1 < menu.getOutputPageCount();
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, Component.literal(menu.getEnergyStored() + " FE"),
                leftPos + 124, topPos + 18, 0xFFFFD36A);
        graphics.drawString(this.font, Component.literal(menu.getWaterAmount() + " mB"),
                leftPos + 124, topPos + 34, 0xFF86D9FF);
        int row = 0;
        if (this.hoveredSlot != null
                && this.hoveredSlot.index >= InfBotanyChamberMenu.SEED_SLOT
                && this.hoveredSlot.index < InfBotanyChamberMenu.SEED_SLOT + InfBotanyChamberMenu.SEED_COUNT) {
            row = this.hoveredSlot.index - InfBotanyChamberMenu.SEED_SLOT;
        }
        graphics.drawString(this.font, Component.literal("R" + (menu.getInputPage() * 9 + row + 1) + " "
                        + menu.getProgressTicks(row) + "/" + menu.getRequiredTicks(row)),
                leftPos + 124, topPos + 50, 0xFFE4F0E8);
        graphics.drawString(this.font,
                Component.literal((menu.getInputPage() + 1) + "/" + menu.getInputPageCount()),
                leftPos + 52, topPos + 76, 0xFFFFFFFF);
        graphics.drawString(this.font,
                Component.literal((menu.getOutputPage() + 1) + "/" + menu.getOutputPageCount()),
                leftPos + 138, topPos + 76, 0xFFFFFFFF);
        ItemStack carried = menu.getCarried();
        if (!carried.isEmpty() && this.hoveredSlot != null
                && this.hoveredSlot.index >= InfBotanyChamberMenu.SEED_SLOT
                && this.hoveredSlot.index < InfBotanyChamberMenu.SEED_SLOT + InfBotanyChamberMenu.SEED_COUNT
                && SeedAdapterRegistry.find(carried).isEmpty()) {
            graphics.drawString(this.font,
                    Component.translatable("gui.infwhat.botany_chamber.invalid_seed"),
                    leftPos + 174, topPos + 104, 0xFFFF6060);
        }
    }
}
