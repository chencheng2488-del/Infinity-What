package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.loot.LootStudioService;
import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.AbstractGui;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.inventory.InventoryScreen;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.item.ArmorStandEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.util.text.TextFormatting;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

public class LootStudioScreen extends Screen {
    private static final int ROW_H = 26;
    private static final int VISIBLE = 4;
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 150;
    private final List<EntityType<?>> entities = new ArrayList<>();
    private int left;
    private int top;
    private int scroll;
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;

    public LootStudioScreen() {
        super(new StringTextComponent("Loot Studio"));
    }

    @Override
    protected void init() {
        entities.clear();
        for (EntityType<?> type : LootStudioService.listEntities()) {
            if (isLiving(type)) {
                entities.add(type);
            }
        }
        left = (width - PANEL_W) / 2;
        top = (height - PANEL_H) / 2;
    }

    private boolean isLiving(EntityType<?> type) {
        Entity entity = type.create(Minecraft.getInstance().level);
        return entity instanceof LivingEntity && !(entity instanceof ArmorStandEntity);
    }

    private int rowAt(double mouseX, double mouseY) {
        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE));
        for (int i = first; i < Math.min(entities.size(), first + VISIBLE); i++) {
            int y = top + 30 + (i - first) * ROW_H;
            if (mouseX >= left + 6 && mouseX < left + PANEL_W - 6
                    && mouseY >= y && mouseY < y + ROW_H - 2) {
                return i;
            }
        }
        return -1;
    }

    @Override
    public void render(MatrixStack matrixStack, int mouseX, int mouseY, float partialTick) {
        renderBackground(matrixStack, (int) partialTick);
        AbstractGui.fill(matrixStack, left, top, left + PANEL_W, top + PANEL_H, 0xE012171A);
        AbstractGui.fill(matrixStack, left, top, left + PANEL_W, top + 1, 0xFF070B0E);
        AbstractGui.fill(matrixStack, left, top + PANEL_H - 1, left + PANEL_W, top + PANEL_H, 0xFF070B0E);
        font.draw(matrixStack, "Loot Studio", left + 8, top + 7, 0xFF7FD08A);
        font.draw(matrixStack, entities.size() + " mobs", left + PANEL_W - 48, top + 7, 0xFF7A8A92);
        font.draw(matrixStack, "double-click a row to edit drops", left + 8, top + 17, 0xFF7A8A92);

        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE));
        for (int i = first; i < Math.min(entities.size(), first + VISIBLE); i++) {
            int y = top + 30 + (i - first) * ROW_H;
            if (i == selected) {
                AbstractGui.fill(matrixStack, left + 6, y, left + PANEL_W - 6, y + ROW_H - 2, 0xFF256B43);
            }
            EntityType<?> type = entities.get(i);
            Entity entity = type.create(Minecraft.getInstance().level);
            if (entity instanceof LivingEntity) {
                InventoryScreen.renderEntityInInventory(left + 16, y + 22, 11,
                        (float) (left + 16) - mouseX, (float) (y + 22) - mouseY, (LivingEntity) entity);
            }
            font.draw(matrixStack, type.getDescription().getString(), left + 36, y + 4, 0xFFF0F5F7);
            ResourceLocation id = type.getRegistryName();
            font.draw(matrixStack, id == null ? "?" : id.toString(), left + 36, y + 15, 0xFF7A8A92);
        }
        super.render(matrixStack, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int index = rowAt(mouseX, mouseY);
        if (index >= 0) {
            long now = System.currentTimeMillis();
            if (index == lastClick && now - lastClickTime <= 500) {
                EntityType<?> type = entities.get(index);
                ResourceLocation table = LootStudioService.defaultLootTable(type);
                if (table != null) {
                    Minecraft.getInstance().setScreen(new LootStudioDetailScreen(type, table));
                }
            } else {
                selected = index;
                lastClick = index;
                lastClickTime = now;
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (!entities.isEmpty()) {
            scroll = Math.max(0, Math.min(entities.size() - VISIBLE,
                    scroll - (int) Math.signum(delta)));
        }
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
