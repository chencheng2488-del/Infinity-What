package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.compat.relics.RelicUpgradeServer;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.network.RelicUpgradeOpenPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Lightweight selector: shows only Relics already carried by the player. */
public class RelicUpgradeScreen extends Screen {
    private static final int COLUMNS = 8;
    private static final int CELL = 24;
    private final int tier;
    private final List<Entry> entries = new ArrayList<>();

    public RelicUpgradeScreen(int tier, List<RelicUpgradeOpenPacket.Candidate> candidates) {
        super(Component.translatable("screen.infwhat.relic_upgrade.title", tier));
        this.tier = tier;
        for (var candidate : candidates) {
            ResourceLocation id = ResourceLocation.tryParse(candidate.itemId());
            Item item = id == null ? null : BuiltInRegistries.ITEM.get(id);
            if (item != null) {
                entries.add(new Entry(candidate.key(), new ItemStack(item), candidate.eligible()));
            }
        }
    }

    private int left() {
        return (this.width - panelWidth()) / 2;
    }

    private int panelWidth() {
        return Math.max(190, COLUMNS * CELL + 24);
    }

    private int top() {
        return Math.max(8, (this.height - panelHeight()) / 2);
    }

    private int panelHeight() {
        return 68 + Math.max(1, (entries.size() + COLUMNS - 1) / COLUMNS) * CELL;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        int x = left();
        int y = top();
        graphics.fill(x, y, x + panelWidth(), y + panelHeight(), 0xE0101014);
        graphics.fill(x + 2, y + 2, x + panelWidth() - 2, y + panelHeight() - 2, 0xE020222A);
        graphics.drawCenteredString(this.font, this.title, x + panelWidth() / 2, y + 8, 0xFFFFD45A);
        graphics.drawCenteredString(this.font,
                Component.translatable("screen.infwhat.relic_upgrade.hint"),
                x + panelWidth() / 2, y + 22, 0xFFA0A0A0);
        int xpCost = RelicUpgradeServer.experienceLevelCost(tier);
        int materialCount = InfinityWhatConfig.relicUpgradeMaterialCount();
        ResourceLocation materialId = ResourceLocation.tryParse(InfinityWhatConfig.relicUpgradeMaterial());
        Item material = materialId == null ? null : BuiltInRegistries.ITEM.get(materialId);
        var costLine = materialCount > 0 && material != null
                && material != net.minecraft.world.item.Items.AIR
                ? Component.literal("XP " + xpCost + "  |  ")
                        .append(new ItemStack(material).getHoverName())
                        .append(" x " + materialCount)
                : Component.literal("XP " + xpCost);
        int cooldownTicks = InfinityWhatConfig.relicUpgradeCooldownTicks();
        if (cooldownTicks > 0) {
            costLine.append(String.format(java.util.Locale.ROOT, "  |  CD %.1fs", cooldownTicks / 20.0D));
        }
        graphics.drawCenteredString(this.font, costLine,
                x + panelWidth() / 2, y + 33, 0xFFE0C080);

        int gridLeft = x + (panelWidth() - COLUMNS * CELL) / 2;
        int gridTop = y + 48;
        Entry hovered = null;
        for (int i = 0; i < entries.size(); i++) {
            Entry entry = entries.get(i);
            int ix = gridLeft + (i % COLUMNS) * CELL;
            int iy = gridTop + (i / COLUMNS) * CELL;
            boolean hover = mouseX >= ix && mouseX < ix + 18 && mouseY >= iy && mouseY < iy + 18;
            graphics.fill(ix - 2, iy - 2, ix + 18, iy + 18,
                    entry.eligible() ? (hover ? 0xFFFFFF80 : 0x8070D070) : 0x40202020);
            graphics.renderItem(entry.stack(), ix, iy);
            if (hover) {
                hovered = entry;
            }
        }
        if (hovered != null) {
            graphics.drawCenteredString(this.font, hovered.stack().getHoverName(),
                    x + panelWidth() / 2, y + panelHeight() - 12,
                    hovered.eligible() ? 0xFFFFFFFF : 0xFF808080);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int gridLeft = left() + (panelWidth() - COLUMNS * CELL) / 2;
            int gridTop = top() + 48;
            for (int i = 0; i < entries.size(); i++) {
                Entry entry = entries.get(i);
                int ix = gridLeft + (i % COLUMNS) * CELL;
                int iy = gridTop + (i / COLUMNS) * CELL;
                if (mouseX >= ix && mouseX < ix + 18 && mouseY >= iy && mouseY < iy + 18) {
                    if (entry.eligible()) {
                        ModNetworking.sendRelicUpgradeSelect(entry.key(), tier);
                        Minecraft.getInstance().setScreen(null);
                    }
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private record Entry(String key, ItemStack stack, boolean eligible) {
    }
}
