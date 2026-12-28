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
        this.imageHeight = 166;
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
                .bounds(leftPos + 8, topPos + 70, 18, 12).build());
        inputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(true, menu.getInputPage() + 1))
                .bounds(leftPos + 54, topPos + 70, 18, 12).build());
        outputPrev = addRenderableWidget(Button.builder(Component.literal("<"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() - 1))
                .bounds(leftPos + 92, topPos + 70, 18, 12).build());
        outputNext = addRenderableWidget(Button.builder(Component.literal(">"),
                button -> ModNetworking.sendFastFurnacePage(false, menu.getOutputPage() + 1))
                .bounds(leftPos + 136, topPos + 70, 18, 12).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF24272E);
        graphics.fill(leftPos + 6, topPos + 82, leftPos + 170, topPos + 160, 0xFF313640);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        inputPrev.active = menu.getInputPage() > 0;
        inputNext.active = menu.getInputPage() + 1 < menu.getInputPageCount();
        outputPrev.active = menu.getOutputPage() > 0;
        outputNext.active = menu.getOutputPage() + 1 < menu.getOutputPageCount();
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, "XP: " + menu.getStoredExperiencePoints(),
                leftPos + 146, topPos + 44, 0xFFFFFF);
        graphics.drawString(this.font,
                (menu.getInputPage() + 1) + "/" + menu.getInputPageCount(),
                leftPos + 32, topPos + 71, 0xFFFFFF);
        graphics.drawString(this.font,
                (menu.getOutputPage() + 1) + "/" + menu.getOutputPageCount(),
                leftPos + 114, topPos + 71, 0xFFFFFF);
    }

}
