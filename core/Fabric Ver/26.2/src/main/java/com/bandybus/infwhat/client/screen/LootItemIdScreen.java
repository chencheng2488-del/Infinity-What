package com.bandybus.infwhat.client.screen;

import net.minecraft.client.input.KeyEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Modal for renaming the selected item entry without leaving FORM. */
public final class LootItemIdScreen extends Screen {
    private final LootStudioJsonEditorScreen parent;
    private final String original;
    private EditBox field;
    private String error = "";

    public LootItemIdScreen(LootStudioJsonEditorScreen parent, String original) {
        super(Component.literal("修改物品 ID"));
        this.parent = parent;
        this.original = original;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = height / 2 - 38;
        field = new EditBox(font, cx - 100, top + 24, 200, 20, Component.literal("ITEM ID"));
        field.setMaxLength(128);
        field.setValue(original);
        addRenderableWidget(field);
        setFocused(field);
        addRenderableWidget(Button.builder(Component.literal("应用"), b -> apply())
                .bounds(cx - 100, top + 54, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("取消"), b -> cancel())
                .bounds(cx + 4, top + 54, 96, 20).build());
    }

    private void apply() {
        String value = field.getValue().trim();
        if (value.isEmpty() || !value.contains(":")) {
            error = "需要命名空间，例如 minecraft:diamond";
            return;
        }
        parent.renameSelectedItem(value);
        Minecraft.getInstance().gui.setScreen(parent);
    }

    private void cancel() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xCC000000);
        int cx = width / 2;
        int top = height / 2 - 38;
        graphics.fill(cx - 112, top - 10, cx + 112, top + 88, 0xFF202326);
        graphics.text(font, "修改物品 ID", cx - 100, top, 0xFFFFD700);
        graphics.text(font, "ITEM ID", cx - 100, top + 12, 0xFF9A9A9A);
        graphics.text(font, "应用后点顶部 SAVE 保存", cx - 100, top + 78, 0xFF858585);
        if (!error.isEmpty()) {
            graphics.text(font, error, cx - 100, top + 40, 0xFFF44747);
        }
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        int scanCode = event.scancode();
        int modifiers = event.modifiers();
        if (keyCode == 256) {
            cancel();
            return true;
        }
        if (keyCode == 257) {
            apply();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        // 1.20.2+ Screen.render paints a background automatically. This screen keeps the
        // 1.20.1 reference ordering (background first, content, then widgets) and thus
        // suppresses the automatic background here.
    }
}
