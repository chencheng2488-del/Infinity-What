package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.block.entity.InfEnergyGeneratorBlockEntity;
import com.bandybus.infwhat.menu.InfEnergyGeneratorMenu;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Compact energy-generator screen: charge slot, output/face toggles and live status. */
public class InfEnergyGeneratorScreen extends AbstractContainerScreen<InfEnergyGeneratorMenu> {
    private Button outputButton;
    private Button autoButton;
    private Button redstoneButton;
    private final Button[] sideButtons = new Button[InfEnergyGeneratorBlockEntity.SIDE_COUNT];

    public InfEnergyGeneratorScreen(InfEnergyGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 166;
    }

    @Override
    protected void init() {
        super.init();
        int x = leftPos;
        int y = topPos;
        for (int i = 0; i < sideButtons.length; i++) {
            int index = i;
            sideButtons[i] = addRenderableWidget(Button.builder(Component.literal(""), button ->
                    ModNetworking.sendEnergyGeneratorAction(
                            InfEnergyGeneratorBlockEntity.ACTION_TOGGLE_SIDE, index))
                    .bounds(x + (i % 2 == 0 ? 6 : 50), y + 16 + (i / 2) * 17, 42, 14).build());
        }
        outputButton = addRenderableWidget(Button.builder(Component.literal(""),
                button -> ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_TOGGLE_OUTPUT, 0))
                .bounds(x + 6, y + 70, 52, 15).build());
        autoButton = addRenderableWidget(Button.builder(Component.literal(""),
                button -> ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_TOGGLE_AUTO_CHARGE, 0))
                .bounds(x + 62, y + 70, 52, 15).build());
        redstoneButton = addRenderableWidget(Button.builder(Component.literal(""),
                button -> ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_CYCLE_REDSTONE, 0))
                .bounds(x + 118, y + 70, 52, 15).build());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF20242A);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF313640);
        graphics.fill(leftPos + 6, topPos + 82, leftPos + 170, topPos + 160, 0xFF252A32);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        InfEnergyGeneratorBlockEntity be = menu.getBlockEntity();
        for (int i = 0; i < sideButtons.length; i++) {
            var direction = net.minecraft.core.Direction.from3DDataValue(i);
            sideButtons[i].setMessage(Component.literal(direction.getSerializedName().toUpperCase()
                    + (be.isOutputSideEnabled(direction) ? " ON" : " OFF")));
        }
        outputButton.setMessage(Component.translatable(be.isOutputEnabled()
                ? "gui.infwhat.energy.output.on" : "gui.infwhat.energy.output.off"));
        autoButton.setMessage(Component.translatable(be.isAutoChargeEnabled()
                ? "gui.infwhat.energy.auto.on" : "gui.infwhat.energy.auto.off"));
        redstoneButton.setMessage(Component.literal(be.getRedstoneMode().key().toUpperCase()));
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawString(this.font, Component.literal("∞ FE"), leftPos + 104, topPos + 20, 0xFFFFD45A);
        graphics.drawString(this.font, Component.translatable("gui.infwhat.energy.total_rate",
                be.getTotalEffectiveRate()), leftPos + 104, topPos + 34, 0xFFFFFFFF);
        graphics.drawString(this.font, Component.literal("Charge"), leftPos + 104, topPos + 48, 0xFFA0A0A0);
    }
}
