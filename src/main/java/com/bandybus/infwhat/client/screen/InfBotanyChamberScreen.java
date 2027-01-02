package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.menu.InfBotanyChamberMenu;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.botany.SeedAdapterRegistry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** B3 screen with visible-page progress and seed/output page controls. */
public class InfBotanyChamberScreen extends AbstractContainerScreen<InfBotanyChamberMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            InfinityWhat.MOD_ID, "textures/gui/container/inf_botany_chamber.png");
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
                .bounds(leftPos + 102, topPos + 74, 16, 12).build());
        outputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendBotanyPage(false, menu.getOutputPage() + 1))
                .bounds(leftPos + 156, topPos + 74, 16, 12).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_one"),
                button -> ModNetworking.sendBotanyTakeOutputs(0))
                .bounds(leftPos + 190, topPos + 105, 80, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_stack"),
                button -> ModNetworking.sendBotanyTakeOutputs(1))
                .bounds(leftPos + 190, topPos + 127, 80, 18).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_all"),
                button -> ModNetworking.sendBotanyTakeOutputs(2))
                .bounds(leftPos + 190, topPos + 149, 80, 18).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0.0F, 0.0F,
                imageWidth, imageHeight, imageWidth, imageHeight);
    }

    /** Re-renders large stacks after super.render so the vanilla count cannot spill into neighbours. */
    private void refreshLargeCountSlots(GuiGraphics graphics) {
        for (Slot slot : menu.slots) {
            ItemStack stack = slot.getItem();
            if (stack.getCount() < 100) {
                continue;
            }
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            graphics.blit(TEXTURE, x, y, (float) slot.x, (float) slot.y,
                    16, 16, imageWidth, imageHeight);
            graphics.renderItem(stack, x, y);
            graphics.renderItemDecorations(this.font, stack, x, y, " ");
            String label = Integer.toString(stack.getCount());
            float scale = Math.min(0.72F, 14.0F / Math.max(1, this.font.width(label)));
            graphics.pose().pushPose();
            graphics.pose().translate(x + 16.0F - this.font.width(label) * scale,
                    y + 16.0F - 8.0F * scale, 200.0F);
            graphics.pose().scale(scale, scale, 1.0F);
            graphics.drawString(this.font, label, 0, 0, 0xFFFFFFFF, true);
            graphics.pose().popPose();
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 26, 6, 0xFFE9FFE6, false);
        graphics.drawString(this.font, Component.translatable("container.inventory"),
                30, 90, 0xFFC4E3D2, false);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        inputPrev.active = menu.getInputPage() > 0;
        inputNext.active = menu.getInputPage() + 1 < menu.getInputPageCount();
        outputPrev.active = menu.getOutputPage() > 0;
        outputNext.active = menu.getOutputPage() + 1 < menu.getOutputPageCount();
        super.render(graphics, mouseX, mouseY, partialTick);
        refreshLargeCountSlots(graphics);
        drawFitted(graphics, menu.getEnergyStored() + " FE",
                leftPos + 198, topPos + 20, 70, 0xFFFFD36A);
        drawFitted(graphics, menu.getWaterAmount() + " mB",
                leftPos + 198, topPos + 36, 70, 0xFF7BD9FF);
        int row = 0;
        if (this.hoveredSlot != null
                && this.hoveredSlot.index >= InfBotanyChamberMenu.SEED_SLOT
                && this.hoveredSlot.index < InfBotanyChamberMenu.SEED_SLOT + InfBotanyChamberMenu.SEED_COUNT) {
            row = this.hoveredSlot.index - InfBotanyChamberMenu.SEED_SLOT;
        }
        ItemStack carried = menu.getCarried();
        boolean invalidSeed = !carried.isEmpty() && this.hoveredSlot != null
                && this.hoveredSlot.index >= InfBotanyChamberMenu.SEED_SLOT
                && this.hoveredSlot.index < InfBotanyChamberMenu.SEED_SLOT + InfBotanyChamberMenu.SEED_COUNT
                && SeedAdapterRegistry.find(carried).isEmpty();
        if (invalidSeed) {
            drawFitted(graphics,
                    Component.translatable("gui.infwhat.botany_chamber.invalid_seed").getString(),
                    leftPos + 198, topPos + 52, 70, 0xFFFF8A80);
        } else {
            drawFitted(graphics, "R" + (menu.getInputPage() * InfBotanyChamberMenu.SEED_COUNT + row + 1) + " "
                            + menu.getProgressTicks(row) + "/" + menu.getRequiredTicks(row),
                    leftPos + 198, topPos + 52, 70, 0xFFD9F5E5);
        }
        graphics.drawString(this.font,
                Component.literal((menu.getInputPage() + 1) + "/" + menu.getInputPageCount()),
                leftPos + 52, topPos + 76, 0xFFFFFFFF);
        graphics.drawString(this.font,
                Component.literal((menu.getOutputPage() + 1) + "/" + menu.getOutputPageCount()),
                leftPos + 128, topPos + 76, 0xFFFFFFFF);
    }

    private void drawFitted(GuiGraphics graphics, String text, int x, int y, int maxWidth, int color) {
        int width = this.font.width(text);
        if (width <= maxWidth) {
            graphics.drawString(this.font, text, x, y, color, true);
            return;
        }
        float scale = maxWidth / (float) Math.max(1, width);
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(this.font, text, 0, 0, color, true);
        graphics.pose().popPose();
    }
}
