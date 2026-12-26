package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.block.entity.InfEnergyGeneratorBlockEntity;
import com.bandybus.infwhat.menu.InfEnergyGeneratorMenu;
import com.bandybus.infwhat.network.ModNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Compact energy-generator screen: charge slot, output/face toggles and live status. */
public class InfEnergyGeneratorScreen extends AbstractContainerScreen<InfEnergyGeneratorMenu> {
    private Button outputButton;
    private Button autoButton;
    private Button redstoneButton;
    private EditBox rateField;
    private EditBox pulseOnField;
    private EditBox pulseOffField;
    private final EditBox[] sideRateFields = new EditBox[InfEnergyGeneratorBlockEntity.SIDE_COUNT];
    private final Button[] sideButtons = new Button[InfEnergyGeneratorBlockEntity.SIDE_COUNT];

    public InfEnergyGeneratorScreen(InfEnergyGeneratorMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 320;
        this.imageHeight = 202;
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
        InfEnergyGeneratorBlockEntity be = menu.getBlockEntity();
        rateField = new EditBox(this.font, x + 90, y + 90, 50, 14, Component.literal("rate"));
        rateField.setMaxLength(10);
        rateField.setValue(Integer.toString(be.getUniformSideRate()));
        addRenderableWidget(rateField);
        addRenderableWidget(Button.builder(Component.literal("Set"), button -> applyRate())
                .bounds(x + 144, y + 89, 26, 16).build());
        pulseOnField = new EditBox(this.font, x + 90, y + 108, 25, 14, Component.literal("on"));
        pulseOnField.setMaxLength(5);
        pulseOnField.setValue(Integer.toString(be.getPulseOnTicks()));
        addRenderableWidget(pulseOnField);
        pulseOffField = new EditBox(this.font, x + 118, y + 108, 25, 14, Component.literal("off"));
        pulseOffField.setMaxLength(5);
        pulseOffField.setValue(Integer.toString(be.getPulseOffTicks()));
        addRenderableWidget(pulseOffField);
        addRenderableWidget(Button.builder(Component.literal("Set"), button -> applyPulse())
                .bounds(x + 145, y + 107, 26, 16).build());
        for (int i = 0; i < sideRateFields.length; i++) {
            int index = i;
            sideRateFields[i] = new EditBox(this.font, x + 216, y + 16 + i * 17, 64, 14,
                    Component.literal("face-rate"));
            sideRateFields[i].setMaxLength(10);
            sideRateFields[i].setValue(Integer.toString(
                    be.getSideRate(net.minecraft.core.Direction.from3DDataValue(i))));
            addRenderableWidget(sideRateFields[i]);
            addRenderableWidget(Button.builder(Component.literal("Set"), button -> applySideRate(index))
                    .bounds(x + 282, y + 15 + i * 17, 30, 16).build());
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF20242A);
        graphics.fill(leftPos + 1, topPos + 1, leftPos + imageWidth - 1, topPos + imageHeight - 1, 0xFF313640);
        graphics.fill(leftPos + 6, topPos + 82, leftPos + 170, topPos + 196, 0xFF252A32);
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
        graphics.drawString(this.font, Component.literal("FE/t"), leftPos + 8, topPos + 94, 0xFFC0C0C0);
        graphics.drawString(this.font, Component.literal("Pulse on/off"), leftPos + 8, topPos + 112, 0xFFC0C0C0);
        graphics.drawString(this.font, Component.literal("Face FE/t"), leftPos + 184, topPos + 4, 0xFFC0C0C0);
        for (int i = 0; i < sideRateFields.length; i++) {
            graphics.drawString(this.font, Component.literal(
                            net.minecraft.core.Direction.from3DDataValue(i).getSerializedName().toUpperCase()),
                    leftPos + 184, topPos + 20 + i * 17, 0xFFC0C0C0);
        }
    }

    private void applyRate() {
        try {
            int value = Integer.parseInt(rateField.getValue().trim());
            if (value >= 0) {
                ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_SET_UNIFORM_RATE, value);
            }
        } catch (NumberFormatException ignored) {
        }
    }

    private void applyPulse() {
        try {
            int on = Integer.parseInt(pulseOnField.getValue().trim());
            int off = Integer.parseInt(pulseOffField.getValue().trim());
            if (on >= InfEnergyGeneratorBlockEntity.MIN_PULSE_TICKS
                    && on <= InfEnergyGeneratorBlockEntity.MAX_PULSE_TICKS
                    && off >= InfEnergyGeneratorBlockEntity.MIN_PULSE_TICKS
                    && off <= InfEnergyGeneratorBlockEntity.MAX_PULSE_TICKS) {
                ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_SET_PULSE_ON, on);
                ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_SET_PULSE_OFF, off);
            }
        } catch (NumberFormatException ignored) {
        }
    }

    private void applySideRate(int index) {
        try {
            int value = Integer.parseInt(sideRateFields[index].getValue().trim());
            if (value >= 0) {
                ModNetworking.sendEnergyGeneratorAction(
                        InfEnergyGeneratorBlockEntity.ACTION_SET_SIDE_RATE_BASE + index, value);
            }
        } catch (NumberFormatException ignored) {
        }
    }
}
