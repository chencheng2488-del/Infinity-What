package com.bandybus.infwhat.client.screen;

import net.minecraft.client.input.KeyEvent;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Small modal used by ADD COMPLEX to enter the child/template ID. */
public final class LootComplexAddScreen extends Screen {
    private static final int[] WIDTHS = {36, 48, 36, 48, 48};
    private static final String[] LABELS = {"ALT", "GROUP", "SEQ", "TABLE", "EMPTY"};

    private final LootStudioJsonEditorScreen parent;
    private final int template;
    private EditBox idField;
    private String error = "";

    public LootComplexAddScreen(LootStudioJsonEditorScreen parent, int template) {
        super(Component.literal("添加 Complex"));
        this.parent = parent;
        this.template = template;
    }

    @Override
    protected void init() {
        int centerX = width / 2;
        int top = height / 2 - 42;
        idField = new EditBox(font, centerX - 90, top + 26, 180, 20,
                Component.literal("ID"));
        idField.setMaxLength(128);
        idField.setValue(template == 3 ? "minecraft:entities/pig" : "minecraft:diamond");
        addRenderableWidget(idField);
        setFocused(idField);
        addRenderableWidget(Button.builder(Component.literal("Add"), b -> add())
                .bounds(centerX - 90, top + 58, 86, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Cancel"), b -> cancel())
                .bounds(centerX + 4, top + 58, 86, 20).build());
    }

    private void add() {
        String id = idField.getValue().trim();
        if (id.isEmpty() || !id.contains(":")) {
            error = "需要命名空间，例如 minecraft:diamond";
            return;
        }
        parent.insertComplexWithId(template, id);
        Minecraft.getInstance().gui.setScreen(parent);
    }

    private void cancel() {
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, 0xCC000000);
        int centerX = width / 2;
        int top = height / 2 - 42;
        graphics.fill(centerX - 110, top - 10, centerX + 110, top + 92, 0xFF202326);
        graphics.text(font, "添加 " + LABELS[template], centerX - 100, top, 0xFFFFD700);
        graphics.text(font, template == 3 ? "LOOT TABLE ID" : "ITEM ID",
                centerX - 90, top + 14, 0xFF9A9A9A);
        graphics.text(font, "生成后点顶部 SAVE 保存", centerX - 100, top + 82, 0xFF858585);
        if (!error.isEmpty()) {
            graphics.text(font, error, centerX - 90, top + 44, 0xFFF44747);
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
            add();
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
