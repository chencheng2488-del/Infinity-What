package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.InfinityWhat;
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
                .bounds(leftPos + 12, topPos + 74, 18, 12).build());
        inputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(true, menu.getInputPage() + 1))
                .bounds(leftPos + 66, topPos + 74, 18, 12).build());
        outputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() - 1))
                .bounds(leftPos + 116, topPos + 74, 18, 12).build());
        outputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() + 1))
                .bounds(leftPos + 170, topPos + 74, 18, 12).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0.0F, 0.0F,
                imageWidth, imageHeight, imageWidth, imageHeight);
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        ItemStack stack = slot.getItem();
        if (stack.getCount() < 100) {
            super.renderSlot(graphics, slot);
            return;
        }
        int x = slot.x;
        int y = slot.y;
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, 100.0F);
        graphics.renderItem(stack, x, y, slot.x + slot.y * this.imageWidth);
        graphics.renderItemDecorations(this.font, stack, x, y, " ");
        graphics.flush();
        graphics.pose().popPose();
        String label = Integer.toString(stack.getCount());
        float scale = Math.min(0.72F, 14.0F / Math.max(1, this.font.width(label)));
        graphics.pose().pushPose();
        graphics.pose().translate(x + 16.0F - this.font.width(label) * scale,
                y + 16.0F - 8.0F * scale, 300.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(this.font, label, 0, 0, 0xFFFFFFFF, true);
        graphics.pose().popPose();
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
                39, 76, 0xFFFFF0D2, false);
        graphics.drawString(this.font,
                Component.literal((menu.getOutputPage() + 1) + "/" + menu.getOutputPageCount()),
                143, 76, 0xFFFFF0D2, false);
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
    }

}
