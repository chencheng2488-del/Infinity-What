package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1799;
import net.minecraft.class_1937;
import net.minecraft.class_2350;
import net.minecraft.class_2540;
import net.minecraft.class_2586;
import net.minecraft.class_3914;

/**
 * Container menu for the Infinity Item Generator: the player inventory plus a single generator
 * slot. The slot always holds exactly one item; while infinite mode is enabled the item becomes
 * an infinite source. Manual retrieval is handled in {@link #method_7593}: left-click gives one item,
 * shift+left-click gives a full stack, and the source is never depleted.
 */
public class InfItemGeneratorMenu extends class_1703 {

    // Generator slot position inside the 184x178 GUI design canvas.
    public static final int SLOT_X = 84;
    public static final int SLOT_Y = 48;

    private static final int PLAYER_SLOTS = 27;
    private static final int HOTBAR_SLOTS = 9;

    /** Index of the generator slot; it is added after the 36 player slots. */
    public static final int GENERATOR_SLOT_INDEX = PLAYER_SLOTS + HOTBAR_SLOTS;

    public static final int BUTTON_TOGGLE_INFINITE = 0;
    public static final int BUTTON_TOGGLE_OUTPUT = 1;
    public static final int BUTTON_TOGGLE_SIDE_BASE = 2;
    public static final int BUTTON_REDSTONE_MODE_BASE = 8;

    private final InfItemGeneratorBlockEntity blockEntity;
    private final class_1937 level;
    private final GeneratorSlot generatorSlot;
    private final List<VisibilitySlot> playerSlots = new ArrayList<>();

    // Client constructor: receives the block pos written by writeScreenOpeningData.
    public InfItemGeneratorMenu(int containerId, class_1661 playerInventory, class_2540 data) {
        this(containerId, playerInventory,
                playerInventory.field_7546.field_6002.method_8321(data.method_10811()));
    }

    // Server constructor.
    public InfItemGeneratorMenu(int containerId, class_1661 playerInventory, class_2586 blockEntity) {
        super(ModMenuTypes.INF_ITEM_GENERATOR, containerId);
        this.blockEntity = (InfItemGeneratorBlockEntity) blockEntity;
        this.level = playerInventory.field_7546.field_6002;

        for (int row = 0; row < 3; ++row) {
            for (int col = 0; col < 9; ++col) {
                VisibilitySlot slot = new VisibilitySlot(playerInventory, col + row * 9 + 9,
                        11 + col * 18, 99 + row * 18);
                this.playerSlots.add(slot);
                this.method_7621(slot);
            }
        }
        for (int col = 0; col < 9; ++col) {
            VisibilitySlot slot = new VisibilitySlot(playerInventory, col, 11 + col * 18, 153);
            this.playerSlots.add(slot);
            this.method_7621(slot);
        }

        this.generatorSlot = new GeneratorSlot(this.blockEntity, SLOT_X, SLOT_Y);
        this.method_7621(this.generatorSlot);
    }

    /**
     * Slot backed directly by the generator block entity. Reads and writes are proxied onto the
     * block entity's internal template item.
     */
    private static class GeneratorSlot extends class_1735 {
        private final InfItemGeneratorBlockEntity blockEntity;
        private boolean visible = true;

        GeneratorSlot(InfItemGeneratorBlockEntity blockEntity, int x, int y) {
            super(new class_1277(1), 0, x, y);
            this.blockEntity = blockEntity;
        }

        @Override
        public class_1799 method_7677() {
            return this.blockEntity.getStoredItem();
        }

        @Override
        public boolean method_7681() {
            return !this.blockEntity.getStoredItem().method_7960();
        }

        @Override
        public void method_7673(class_1799 stack) {
            this.blockEntity.setStoredItem(stack);
        }

        @Override
        public void method_7668() {
            this.blockEntity.method_5431();
        }

        @Override
        public class_1799 method_7671(int amount) {
            class_1799 stored = this.blockEntity.getStoredItem();
            if (stored.method_7960() || amount <= 0) {
                return class_1799.field_8037;
            }
            class_1799 removed = stored.method_7972();
            removed.method_7939(Math.min(amount, stored.method_7947()));
            this.blockEntity.removeStored(removed.method_7947());
            return removed;
        }

        @Override
        public boolean method_7680(class_1799 stack) {
            return this.blockEntity.canInsertItem(stack);
        }

        @Override
        public boolean method_7674(class_1657 player) {
            return !this.blockEntity.isInfinite();
        }

        @Override
        public int method_7675() {
            return 1;
        }

        @Override
        public boolean method_7682() {
            return this.visible;
        }

        void setVisible(boolean visible) {
            this.visible = visible;
        }
    }

    @Override
    public boolean method_7597(class_1657 player) {
        return method_17695(
                class_3914.method_17392(this.level, this.blockEntity.method_11016()),
                player,
                ModBlocks.INF_ITEM_GENERATOR);
    }

    @Override
    public class_1799 method_7601(class_1657 player, int index) {
        class_1735 slot = this.field_7761.get(index);
        if (!slot.method_7681()) {
            return class_1799.field_8037;
        }
        class_1799 stack = slot.method_7677();
        class_1799 copy = stack.method_7972();

        if (index == GENERATOR_SLOT_INDEX) {
            // Never let a locked (infinite) slot be shifted out.
            if (this.blockEntity.isInfinite()
                    || !this.method_7616(stack, 0, PLAYER_SLOTS + HOTBAR_SLOTS, false)) {
                return class_1799.field_8037;
            }
        } else {
            // 1.16.5's moveItemStackTo merges with the item's stack limit, not the slot limit;
            // shift-click would merge the whole pile into the template slot. Move one only.
            boolean moved = false;
            class_1735 templateSlot = this.field_7761.get(GENERATOR_SLOT_INDEX);
            if (!stack.method_7960() && templateSlot.method_7680(stack) && templateSlot.method_7677().method_7960()) {
                class_1799 single = stack.method_7972();
                single.method_7939(1);
                templateSlot.method_7673(single);
                templateSlot.method_7668();
                stack.method_7934(1);
                moved = true;
            }
            if (!moved && index < PLAYER_SLOTS) {
                moved = this.method_7616(stack, PLAYER_SLOTS, PLAYER_SLOTS + HOTBAR_SLOTS, false);
            } else if (!moved) {
                moved = this.method_7616(stack, 0, PLAYER_SLOTS, false);
            }
            if (!moved) {
                return class_1799.field_8037;
            }
        }

        if (stack.method_7960()) {
            slot.method_7673(class_1799.field_8037);
        } else {
            slot.method_7668();
        }
        return copy;
    }

    public InfItemGeneratorBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    public boolean isInfinite() {
        return this.blockEntity.isInfinite();
    }

    public boolean isInfiniteModeEnabled() {
        return this.blockEntity.isInfiniteModeEnabled();
    }

    public boolean isOutputEnabled() {
        return this.blockEntity.isOutputEnabled();
    }

    public int getUniformSideRate() {
        return this.blockEntity.getUniformSideRate();
    }

    public boolean hasMixedSideRates() {
        return this.blockEntity.hasMixedSideRates();
    }

    public int getSideRate(class_2350 direction) {
        return this.blockEntity.getSideRate(direction);
    }

    public long getTotalEffectiveRate() {
        return this.blockEntity.getTotalEffectiveRate();
    }

    public boolean isOutputSideEnabled(class_2350 direction) {
        return this.blockEntity.isOutputSideEnabled(direction);
    }

    public RedstoneMode getRedstoneMode() {
        return this.blockEntity.getRedstoneMode();
    }

    public int getPulseOnTicks() {
        return this.blockEntity.getPulseOnTicks();
    }

    public int getPulseOffTicks() {
        return this.blockEntity.getPulseOffTicks();
    }

    public int getBatchSize() {
        return this.blockEntity.getBatchSize();
    }

    /** Hides the stored item slot while the screen displays its separate I/O settings page. */
    public void setGeneratorSlotVisible(boolean visible) {
        this.generatorSlot.setVisible(visible);
    }

    /** Hides the player inventory while a face detail / redstone / batch page is open. */
    public void setPlayerSlotsVisible(boolean visible) {
        for (VisibilitySlot slot : this.playerSlots) {
            slot.setVisible(visible);
        }
    }

    @Override
    public boolean method_7604(class_1657 player, int buttonId) {
        // Vanilla invokes this on the client when a GUI button is pressed and again on the
        // server from ServerboundContainerButtonClickPacket. Only the server changes saved data.
        if (player.field_6002.field_9236) {
            return true;
        }
        if (buttonId == BUTTON_TOGGLE_INFINITE) {
            this.blockEntity.setInfiniteModeEnabled(!this.blockEntity.isInfiniteModeEnabled());
            return true;
        }
        if (buttonId == BUTTON_TOGGLE_OUTPUT) {
            this.blockEntity.setOutputEnabled(!this.blockEntity.isOutputEnabled());
            return true;
        }
        int sideDataValue = buttonId - BUTTON_TOGGLE_SIDE_BASE;
        if (sideDataValue >= 0 && sideDataValue < class_2350.values().length) {
            this.blockEntity.toggleOutputSide(class_2350.method_10143(sideDataValue));
            return true;
        }
        int redstoneMode = buttonId - BUTTON_REDSTONE_MODE_BASE;
        if (redstoneMode >= 0 && redstoneMode < RedstoneMode.values().length) {
            this.blockEntity.setRedstoneMode(RedstoneMode.byId(redstoneMode));
            return true;
        }
        return false;
    }

    /** The single template item held by the generator (used by the screen to label the slot). */
    public class_1799 getStoredItem() {
        return this.blockEntity.getStoredItem();
    }

    /**
     * Manual infinite retrieval while infinite mode is enabled. Vanilla would try to move the
     * whole stack, but the stored stack is only one unit, so intercept the click here:
     * left-click hands out one item, shift+left-click hands out a full stack into the inventory.
     * All other click types are ignored while the slot is locked in infinite mode.
     */
    @Override
    public class_1799 method_7593(int slotId, int button, class_1713 clickType, class_1657 player) {
        if (slotId == GENERATOR_SLOT_INDEX && this.blockEntity.isInfinite()) {
            if (clickType == class_1713.field_7790 && button == 0) {
                takeFromInfinite(player, 1, false);
            } else if (clickType == class_1713.field_7794 && button == 0) {
                takeFromInfinite(player, getInfiniteStackSize(), true);
            }
            return class_1799.field_8037;
        }
        return super.method_7593(slotId, button, clickType, player);
    }

    private int getInfiniteStackSize() {
        class_1799 stored = this.blockEntity.getStoredItem();
        return stored.method_7960() ? 1 : stored.method_7914();
    }

    /**
     * Pulls {@code amount} items out of the infinite source and gives them to the player, either
     * into the carried stack or straight into the inventory (shift-click). The source is never
     * depleted.
     */
    private void takeFromInfinite(class_1657 player, int amount, boolean toInventory) {
        class_1799 taken = this.blockEntity.extractStored(amount);
        if (taken.method_7960()) {
            return;
        }
        if (toInventory) {
            if (!player.field_7514.method_7394(taken)) {
                player.method_7328(taken, false);
            }
            return;
        }
        class_1799 carried = player.field_7514.method_7399();
        if (carried.method_7960()) {
            player.field_7514.method_7396(taken);
        } else if (class_1799.method_7984(carried, taken)) {
            int space = carried.method_7914() - carried.method_7947();
            int moved = Math.min(space, taken.method_7947());
            if (moved > 0) {
                carried.method_7933(moved);
            }
            int leftover = taken.method_7947() - moved;
            if (leftover > 0) {
                class_1799 rest = taken.method_7972();
                rest.method_7939(leftover);
                if (!player.field_7514.method_7394(rest)) {
                    player.method_7328(rest, false);
                }
            }
            player.field_7514.method_7396(carried);
        } else if (!player.field_7514.method_7394(taken)) {
            player.method_7328(taken, false);
        }
    }
}
