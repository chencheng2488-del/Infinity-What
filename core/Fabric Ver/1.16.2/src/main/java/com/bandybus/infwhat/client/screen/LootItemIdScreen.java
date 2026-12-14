package com.bandybus.infwhat.client.screen;

import static net.minecraft.class_332.method_25294;

import net.minecraft.class_2585;
import net.minecraft.class_310;
import net.minecraft.class_342;
import net.minecraft.class_4185;
import net.minecraft.class_437;
import net.minecraft.class_4587;

/** Modal for renaming the selected item entry without leaving FORM. */
public final class LootItemIdScreen extends class_437 {
    private final LootStudioJsonEditorScreen parent;
    private final String original;
    private class_342 field;
    private String error = "";

    public LootItemIdScreen(LootStudioJsonEditorScreen parent, String original) {
        super(new class_2585("修改物品 ID"));
        this.parent = parent;
        this.original = original;
    }

    @Override
    protected void method_25426() {
        int cx = field_22789 / 2;
        int top = field_22790 / 2 - 38;
        field = new class_342(field_22793, cx - 100, top + 24, 200, 20, new class_2585("ITEM ID"));
        field.method_1880(128);
        field.method_1852(original);
        method_25411(field);
        method_25395(field);
        method_25411(new class_4185(cx - 100, top + 54, 96, 20, new class_2585("应用"), b -> apply()));
        method_25411(new class_4185(cx + 4, top + 54, 96, 20, new class_2585("取消"), b -> cancel()));
    }

    private void apply() {
        String value = field.method_1882().trim();
        if (value.isEmpty() || !value.contains(":")) {
            error = "需要命名空间，例如 minecraft:diamond";
            return;
        }
        parent.renameSelectedItem(value);
        class_310.method_1551().method_1507(parent);
    }

    private void cancel() {
        class_310.method_1551().method_1507(parent);
    }

    @Override
    public void method_25394(class_4587 graphics, int mouseX, int mouseY, float partialTick) {
        method_25294(graphics, 0, 0, field_22789, field_22790, 0xCC000000);
        int cx = field_22789 / 2;
        int top = field_22790 / 2 - 38;
        method_25294(graphics, cx - 112, top - 10, cx + 112, top + 88, 0xFF202326);
        field_22793.method_1720(graphics, "修改物品 ID", cx - 100, top, 0xFFFFD700);
        field_22793.method_1720(graphics, "ITEM ID", cx - 100, top + 12, 0xFF9A9A9A);
        field_22793.method_1720(graphics, "应用后点顶部 SAVE 保存", cx - 100, top + 78, 0xFF858585);
        if (!error.isEmpty()) {
            field_22793.method_1720(graphics, error, cx - 100, top + 40, 0xFFF44747);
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
            apply();
            return true;
        }
        return super.method_25404(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean method_25421() {
        return false;
    }
}
