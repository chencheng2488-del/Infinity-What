package com.bandybus.infwhat.client.screen;

import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Entity list; double-click a row to open the drop editor. */
public class LootStudioScreen extends Screen {

    private static final int ROW_H = 26;
    private static final int VISIBLE_ROWS = 4;
    private static final int PANEL_W = 220;
    private static final int PANEL_H = 150;

    private static final int PANEL_BG = 0xE012171A;
    private static final int PANEL_BORDER = 0xFF070B0E;
    private static final int ROW_SELECTED = 0xFF256B43;
    private static final int ROW_HOVER = 0xFF303B42;
    private static final int TEXT = 0xFFF0F5F7;
    private static final int TEXT_MUTED = 0xFF7A8A92;
    private static final int TEXT_ACCENT = 0xFF7FD08A;

    private final List<EntityType<?>> entities = new ArrayList<>();
    private final Map<EntityType<?>, LivingEntity> previews = new HashMap<>();
    private int left;
    private int top;
    private int scroll;
    private int selected = -1;
    private int lastClick = -1;
    private long lastClickTime;

    public LootStudioScreen() {
        super(Component.literal("Loot Studio"));
    }

    @Override
    protected void init() {
        entities.clear();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            if (LootStudioService.defaultLootTable(type) != null && isBiological(type)) {
                entities.add(type);
            }
        }
        entities.sort((a, b) -> EntityType.getKey(a).toString().compareTo(EntityType.getKey(b).toString()));
        this.left = (this.width - PANEL_W) / 2;
        this.top = (this.height - PANEL_H) / 2;
    }

    private int rowAt(double mouseX, double mouseY) {
        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE_ROWS));
        int last = Math.min(entities.size(), first + VISIBLE_ROWS);
        for (int index = first; index < last; index++) {
            int rowY = top + 30 + (index - first) * ROW_H;
            if (mouseX >= left + 6 && mouseX < left + PANEL_W - 6
                    && mouseY >= rowY && mouseY < rowY + ROW_H - 2) {
                return index;
            }
        }
        return -1;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        this.renderBackground(graphics);
        graphics.fill(left - 1, top - 1, left + PANEL_W + 1, top + PANEL_H + 1, PANEL_BORDER);
        graphics.fill(left, top, left + PANEL_W, top + PANEL_H, PANEL_BG);
        graphics.drawString(this.font, Component.literal("Loot Studio"), left + 8, top + 7, TEXT_ACCENT);
        graphics.drawString(this.font, Component.literal("double-click a row to edit drops"),
                left + 8, top + 18, TEXT_MUTED);

        int first = Math.min(scroll, Math.max(0, entities.size() - VISIBLE_ROWS));
        int last = Math.min(entities.size(), first + VISIBLE_ROWS);
        for (int index = first; index < last; index++) {
            EntityType<?> type = entities.get(index);
            int rowY = top + 30 + (index - first) * ROW_H;
            boolean hovered = rowAt(mouseX, mouseY) == index;
            if (index == selected) {
                graphics.fill(left + 6, rowY, left + PANEL_W - 6, rowY + ROW_H - 2, ROW_SELECTED);
            } else if (hovered) {
                graphics.fill(left + 6, rowY, left + PANEL_W - 6, rowY + ROW_H - 2, ROW_HOVER);
            }

            LivingEntity preview = previews.computeIfAbsent(type, this::createPreview);
            if (preview != null) {
                int modelScale = previewScale(preview, 12);
                graphics.enableScissor(left + 2, rowY, left + 32, rowY + ROW_H - 2);
                InventoryScreen.renderEntityInInventoryFollowsMouse(
                        graphics, left + 18, rowY + ROW_H - 4, modelScale,
                        (float) (left + 16) - (float) mouseX,
                        (float) (rowY + ROW_H - 4) - (float) mouseY, preview);
                graphics.disableScissor();
            }
            String name = type.getDescription().getString();
            ResourceLocation id = EntityType.getKey(type);
            graphics.drawString(this.font, name, left + 36, rowY + 4, TEXT);
            graphics.drawString(this.font, id.toString(), left + 36, rowY + 15, TEXT_MUTED);
            graphics.drawString(this.font, ">", left + PANEL_W - 12, rowY + 8, TEXT_MUTED);
        }

        if (entities.size() > VISIBLE_ROWS) {
            graphics.drawString(this.font, (first + 1) + "/" + entities.size(),
                    left + PANEL_W - 48, top + 7, TEXT_MUTED);
        }
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private boolean isBiological(EntityType<?> type) {
        try {
            Entity entity = type.create(Minecraft.getInstance().level);
            return entity instanceof LivingEntity
                    && !(entity instanceof net.minecraft.world.entity.decoration.ArmorStand);
        } catch (RuntimeException ignored) {
            return false;
        }
    }

    private int previewScale(LivingEntity entity, int base) {
        float height = Math.max(0.5F, entity.getBbHeight());
        float factor = Math.min(1.0F, 1.8F / height);
        return Math.max(2, Math.round(base * factor));
    }

    private LivingEntity createPreview(EntityType<?> type) {
        try {
            Entity entity = type.create(Minecraft.getInstance().level);
            return entity instanceof LivingEntity living ? living : null;
        } catch (RuntimeException ignored) {
            return null;
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int index = rowAt(mouseX, mouseY);
            if (index >= 0) {
                long now = System.currentTimeMillis();
                if (index == lastClick && now - lastClickTime <= 500) {
                    Minecraft.getInstance().setScreen(new LootStudioDetailScreen(entities.get(index)));
                } else {
                    selected = index;
                    lastClick = index;
                    lastClickTime = now;
                }
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (entities.size() > VISIBLE_ROWS) {
            scroll = Math.max(0, Math.min(entities.size() - VISIBLE_ROWS,
                    scroll + (delta < 0 ? 1 : -1)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
