package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.InfinityWhat;
import com.mojang.blaze3d.systems.RenderSystem;
import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** Paged B2 furnace screen with bulk output take buttons. */
public class InfFastFurnaceScreen extends AbstractContainerScreen<InfFastFurnaceMenu> {
    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            InfinityWhat.MOD_ID, "textures/gui/container/inf_fast_furnace.png");
    private Button inputPrev;
    private Button inputNext;
    private Button outputPrev;
    private Button outputNext;

    public InfFastFurnaceScreen(InfFastFurnaceMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 196;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_xp"),
                button -> ModNetworking.sendFastFurnaceTakeXp())
                .bounds(leftPos + 211, topPos + 94, 94, 17).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_one"),
                button -> ModNetworking.sendFastFurnaceTakeOutputs(0))
                .bounds(leftPos + 211, topPos + 115, 94, 17).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_stack"),
                button -> ModNetworking.sendFastFurnaceTakeOutputs(1))
                .bounds(leftPos + 211, topPos + 136, 94, 17).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.infwhat.fast_furnace.take_all"),
                button -> ModNetworking.sendFastFurnaceTakeOutputs(2))
                .bounds(leftPos + 211, topPos + 157, 94, 17).build());
        inputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendFastFurnacePage(true, menu.getInputPage() - 1))
                .bounds(leftPos + 14, topPos + 74, 18, 12).build());
        inputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(true, menu.getInputPage() + 1))
                .bounds(leftPos + 54, topPos + 74, 18, 12).build());
        outputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() - 1))
                .bounds(leftPos + 132, topPos + 74, 18, 12).build());
        outputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() + 1))
                .bounds(leftPos + 172, topPos + 74, 18, 12).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0.0F, 0.0F,
                imageWidth, imageHeight, imageWidth, imageHeight);
    }

    /** Repaints the slot bays and redraws every stack so 100+ counts stay inside their slots. */
    private void refreshLargeCountSlots(GuiGraphics graphics) {
        RenderSystem.disableDepthTest();
        try {
            // Finish the vanilla slot/count batch first, then paint one z-layer above its z=300 count text.
            graphics.flush();
            graphics.pose().pushPose();
            graphics.pose().translate(0.0F, 0.0F, 301.0F);
            // Clear the processing area and the player inventory area, including any digits that spilled.
            graphics.blit(TEXTURE, leftPos, topPos + 16, 0.0F, 16.0F,
                    200, 58, imageWidth, imageHeight);
            graphics.blit(TEXTURE, leftPos, topPos + 98, 0.0F, 98.0F,
                    181, 93, imageWidth, imageHeight);
            for (Slot slot : menu.slots) {
                ItemStack stack = slot.getItem();
                if (stack.isEmpty()) {
                    continue;
                }
                int x = leftPos + slot.x;
                int y = topPos + slot.y;
                graphics.renderItem(stack, x, y);
                if (stack.getCount() < 100) {
                    graphics.renderItemDecorations(this.font, stack, x, y);
                    continue;
                }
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
            if (this.hoveredSlot != null && this.hoveredSlot.isHighlightable()) {
                renderSlotHighlight(graphics, leftPos + this.hoveredSlot.x,
                        topPos + this.hoveredSlot.y, 0);
            }
            graphics.pose().popPose();
            graphics.flush();
        } finally {
            RenderSystem.enableDepthTest();
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, 26, 6, 0xFFFFE5B0, false);
        graphics.drawString(this.font, Component.translatable("container.inventory"),
                8, 90, 0xFFC6D5E8, false);
        String xpLabel = "XP: " + menu.getStoredExperiencePoints();
        int xpWidth = Math.min(this.font.width(xpLabel), 68);
        drawFitted(graphics, xpLabel, 234 + (68 - xpWidth) / 2, 40, 68, 0xFFFFD36A);
        graphics.drawString(this.font,
                Component.literal((menu.getInputPage() + 1) + "/" + menu.getInputPageCount()),
                34, 76, 0xFFFFF0D2, false);
        graphics.drawString(this.font,
                Component.literal((menu.getOutputPage() + 1) + "/" + menu.getOutputPageCount()),
                152, 76, 0xFFFFF0D2, false);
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

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        inputPrev.active = menu.getInputPage() > 0;
        inputNext.active = menu.getInputPage() + 1 < menu.getInputPageCount();
        outputPrev.active = menu.getOutputPage() > 0;
        outputNext.active = menu.getOutputPage() + 1 < menu.getOutputPageCount();
        super.render(graphics, mouseX, mouseY, partialTick);
        refreshLargeCountSlots(graphics);
    }

}
