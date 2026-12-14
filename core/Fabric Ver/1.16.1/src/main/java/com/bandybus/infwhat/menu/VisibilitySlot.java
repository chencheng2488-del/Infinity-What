package com.bandybus.infwhat.menu;

import net.minecraft.class_1263;
import net.minecraft.class_1735;

/** A player-inventory slot that can be hidden without rebuilding the menu. */
public class VisibilitySlot extends class_1735 {
    private boolean visible = true;

    public VisibilitySlot(class_1263 container, int slot, int x, int y) {
        super(container, slot, x, y);
    }

    public void setVisible(boolean visible) {
        this.visible = visible;
    }

    @Override
    public boolean method_7682() {
        return this.visible;
    }
}
