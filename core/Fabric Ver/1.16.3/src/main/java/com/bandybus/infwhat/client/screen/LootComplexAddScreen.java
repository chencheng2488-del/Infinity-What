package com.bandybus.infwhat.client.screen;

import static net.minecraft.class_332.method_25294;

import net.minecraft.class_2585;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;

/** Small modal used by ADD COMPLEX to enter the child/template ID. */
public final class LootComplexAddScreen extends class_437 {
    private static final int[] WIDTHS = {36, 48, 36, 48, 48};
    private static final String[] LABELS = {"ALT", "GROUP", "SEQ", "TABLE", "EMPTY"};

    private final LootStudioJsonEditorScreen parent;
    private final int template;
    private class_342 idField;
    private String error = "";

    public LootComplexAddScreen(LootStudioJsonEditorScreen parent, int template) {
        super(new class_2585("添加 Complex"));
        this.parent = parent;
        this.template = template;
    }

    @Override
    protected void method_25426() {
        int centerX = field_22789 / 2;
        int top = field_22790 / 2 - 42;
        idField = new class_342(field_22793, centerX - 90, top + 26, 180, 20,
                new class_2585("ID"));
        idField.method_1880(128);
        idField.method_1852(template == 3 ? "minecraft:entities/pig" : "minecraft:diamond");
        method_25411(idField);
        method_25395(idField);
        method_25411(new class_4185(centerX - 90, top + 58, 86, 20, new class_2585("Add"), b -> add()));
        method_25411(new class_4185(centerX + 4, top + 58, 86, 20, new class_2585("Cancel"), b -> cancel()));
    }

    private void add() {
        String id = idField.method_1882().trim();
        if (id.isEmpty() || !id.contains(":")) {
            error = "需要命名空间，例如 minecraft:diamond";
            return;
        }
        parent.insertComplexWithId(template, id);
        class_310.method_1551().method_1507(parent);
    }

    private void cancel() {
        class_310.method_1551().method_1507(parent);
    }

    @Override
    public void method_25394(class_4587 graphics, int mouseX, int mouseY, float partialTick) {
        method_25294(graphics, 0, 0, field_22789, field_22790, 0xCC000000);
        int centerX = field_22789 / 2;
        int top = field_22790 / 2 - 42;
        method_25294(graphics, centerX - 110, top - 10, centerX + 110, top + 92, 0xFF202326);
        field_22793.method_1720(graphics, "添加 " + LABELS[template], centerX - 100, top, 0xFFFFD700);
        field_22793.method_1720(graphics, template == 3 ? "LOOT TABLE ID" : "ITEM ID", centerX - 90, top + 14, 0xFF9A9A9A);
        field_22793.method_1720(graphics, "生成后点顶部 SAVE 保存", centerX - 100, top + 82, 0xFF858585);
        if (!error.isEmpty()) {
            field_22793.method_1720(graphics, error, centerX - 90, top + 44, 0xFFF44747);
        }
        super.method_25394(graphics, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean method_25404(int keyCode, int scanCode, int modifiers) {
        if (keyCode == 256) {
            cancel();
            return true;
        }
        if (keyCode == 257) {
            add();
            return true;
        }
        return super.method_25404(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean method_25421() {
        return false;
    }
}
