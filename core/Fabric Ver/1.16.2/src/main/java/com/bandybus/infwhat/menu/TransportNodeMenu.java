package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2338;
import net.minecraft.class_2540;
import net.minecraft.class_3914;

/** Slotless menu for the Transport Node GUI. */
public class TransportNodeMenu extends class_1703 {

    private final class_2338 nodePos;
    private final class_1937 level;

    public TransportNodeMenu(int containerId, class_1661 inventory, class_2540 data) {
        this(containerId, inventory, data.method_10811());
    }

    public TransportNodeMenu(int containerId, class_1661 inventory, class_2338 nodePos) {
        super(ModMenuTypes.TRANSPORT_NODE, containerId);
        this.nodePos = nodePos;
        this.level = inventory.field_7546.field_6002;
    }

    public class_2338 nodePos() {
        return nodePos;
    }

    @Override
    public boolean method_7597(class_1657 player) {
        return method_17695(class_3914.method_17392(level, nodePos), player,
                ModBlocks.TRANSPORT_NODE);
    }

    @Override
    public class_1799 method_7601(class_1657 player, int index) {
        return class_1799.field_8037;
    }
}
