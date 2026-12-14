package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.class_1277;
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_1713;
import net.minecraft.class_1735;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1802;
import net.minecraft.class_1937;
import net.minecraft.class_2350;
import net.minecraft.class_2540;
import net.minecraft.class_2586;
import net.minecraft.class_2653;
import net.minecraft.class_3222;
import net.minecraft.class_3611;
import net.minecraft.class_3612;
import net.minecraft.class_3914;

/**
 * Container menu for the Infinity Fluid Generator. There are no item slots for the machine
 * itself, only the player inventory; the fluid is read straight from the block entity, which
 * is kept in sync with the client through the block entity update packet.
 *
 * 1.16.5 Fabric has no container-item fluid API, so the tank slot is handled manually with
 * vanilla water/lava buckets.
 */
public class InfFluidGeneratorMenu extends class_1703 {

    // Fluid tank geometry inside the GUI, also used by the screen.
    public static final int TANK_X = 26;
    public static final int TANK_Y = 23;
    public static final int TANK_WIDTH = 16;
    public static final int TANK_HEIGHT = 40;

    public static final int BUTTON_TOGGLE_OUTPUT = 0;
    public static final int BUTTON_TOGGLE_SIDE_BASE = 1;
    public static final int BUTTON_CLEAR_FLUID = 7;
    public static final int BUTTON_REDSTONE_MODE_BASE = 8;

    private static final int PLAYER_SLOTS = 27;
    private static final int HOTBAR_SLOTS = 9;
    private static final long BUCKET_MB = 1_000L;

    /** Index of the tank slot inside {@link #field_7761}; it is added after the 36 player slots. */
    public static final int FLUID_SLOT_INDEX = PLAYER_SLOTS + HOTBAR_SLOTS;

    private final InfFluidGeneratorBlockEntity blockEntity;
    private final class_1937 level;
    private final List<VisibilitySlot> playerSlots = new ArrayList<>();

    // Client constructor: receives the block pos written by writeScreenOpeningData.
    public InfFluidGeneratorMenu(int containerId, class_1661 playerInventory, class_2540 data) {
        this(containerId, playerInventory,
                playerInventory.field_7546.field_6002.method_8321(data.method_10811()));
    }

    // Server constructor.
    public InfFluidGeneratorMenu(int containerId, class_1661 playerInventory, class_2586 blockEntity) {
        super(ModMenuTypes.INF_FLUID_GENERATOR, containerId);
        this.blockEntity = (InfFluidGeneratorBlockEntity) blockEntity;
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

        // Display-only slot over the tank. It never stores items; bucket interactions are
        // handled in clicked(...) so a fluid container on the cursor can be used directly.
        // This synthetic slot is deliberately inactive and offscreen: the screen routes clicks
        // over the larger visible tank area here, but vanilla must not draw a 16x16 hover overlay.
        this.method_7621(new FluidSlot(-100, -100));
    }

    /** Hides the player inventory while a face detail / redstone / batch page is open. */
    public void setPlayerSlotsVisible(boolean visible) {
        for (VisibilitySlot slot : this.playerSlots) {
            slot.setVisible(visible);
        }
    }

    /**
     * Direct bucket interaction with the tank slot: while the GUI is open, a vanilla bucket on
     * the cursor can be exchanged with the tank. Without an open GUI the block only supports
     * the GUI, because this branch has no generic fluid handler.
     */
    @Override
    public class_1799 method_7593(int slotId, int button, class_1713 clickType, class_1657 player) {
        if (slotId == FLUID_SLOT_INDEX && clickType == class_1713.field_7790 && (button == 0 || button == 1)) {
            // Run on both sides. The client predicts the same result so the cursor stack updates
            // immediately, and the server remains authoritative and re-sends the real stack.
            handleFluidContainer(player);
            syncCarried(player);
            return class_1799.field_8037;
        }
        return super.method_7593(slotId, button, clickType, player);
    }

    private void handleFluidContainer(class_1657 player) {
        class_1799 carried = player.field_7514.method_7399();
        if (carried.method_7960()) {
            return;
        }
        if (carried.method_7909() == class_1802.field_8550) {
            if (this.blockEntity.getStoredFluid() == class_3612.field_15906
                    || this.blockEntity.getStoredAmount() < BUCKET_MB) {
                return;
            }
            class_1792 bucket = this.blockEntity.getStoredFluid().method_15774();
            if (bucket == class_1802.field_8162 || bucket == class_1802.field_8550) {
                return;
            }
            this.blockEntity.extractFluid(BUCKET_MB);
            player.field_7514.method_7396(new class_1799(bucket));
            return;
        }
        class_3611 fluid = bucketFluid(carried.method_7909());
        if (fluid == class_3612.field_15906) {
            return;
        }
        if (this.blockEntity.insertFluid(fluid, BUCKET_MB) > 0L) {
            player.field_7514.method_7396(new class_1799(class_1802.field_8550));
        }
    }

    /**
     * 1.16.5's {@link class_1703#method_7623()} only diffs slot contents, so a
     * carried stack changed here would stay stale on the client until the GUI is reopened.
     * Send the authoritative cursor stack explicitly.
     */
    private void syncCarried(class_1657 player) {
        if (player.field_6002.field_9236 || !(player instanceof class_3222)) {
            return;
        }
        this.method_7623();
        ((class_3222) player).field_13987.method_14364(
                new class_2653(-1, -1, player.field_7514.method_7399()));
    }

    /** Vanilla 1.16.5 only has water and lava as fluid buckets. */
    private static class_3611 bucketFluid(class_1792 item) {
        if (item == class_1802.field_8705) {
            return class_3612.field_15910;
        }
        if (item == class_1802.field_8187) {
            return class_3612.field_15908;
        }
        return class_3612.field_15906;
    }

    /** Inactive menu target used only by explicit bucket clicks routed from the screen. */
    private static class FluidSlot extends class_1735 {
        FluidSlot(int x, int y) {
            super(new class_1277(1), 0, x, y);
        }

        @Override
        public boolean method_7680(class_1799 stack) {
            return false;
        }

        @Override
        public boolean method_7674(class_1657 player) {
            return false;
        }

        @Override
        public boolean method_7682() {
            return false;
        }
    }

    @Override
    public boolean method_7597(class_1657 player) {
        return method_17695(
                class_3914.method_17392(this.level, this.blockEntity.method_11016()),
                player,
                ModBlocks.INF_FLUID_GENERATOR);
    }

    @Override
    public class_1799 method_7601(class_1657 player, int index) {
        class_1735 slot = this.field_7761.get(index);
        if (!slot.method_7681()) {
            return class_1799.field_8037;
        }
        class_1799 stack = slot.method_7677();
        class_1799 copy = stack.method_7972();

        if (index < PLAYER_SLOTS) {
            if (!this.method_7616(stack, PLAYER_SLOTS, PLAYER_SLOTS + HOTBAR_SLOTS, false)) {
                return class_1799.field_8037;
            }
        } else {
            if (!this.method_7616(stack, 0, PLAYER_SLOTS, false)) {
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

    public InfFluidGeneratorBlockEntity getBlockEntity() {
        return this.blockEntity;
    }

    public class_3611 getStoredFluid() {
        return this.blockEntity.getStoredFluid();
    }

    public boolean isInfinite() {
        return this.blockEntity.isInfinite();
    }

    /** Display amount in millibuckets; {@link Long#MAX_VALUE} while infinite. */
    public long getAmount() {
        return this.blockEntity.getStoredAmount();
    }

    public boolean isOutputEnabled() {
        return this.blockEntity.isOutputEnabled();
    }

    public long getSideRateMb(class_2350 direction) {
        return this.blockEntity.getSideRateMb(direction);
    }

    public long getTotalEffectiveRateMb() {
        return this.blockEntity.getTotalEffectiveRateMb();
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

    public long getUniformSideRateMb() {
        return this.blockEntity.getUniformSideRateMb();
    }

    public boolean hasMixedSideRates() {
        return this.blockEntity.hasMixedSideRates();
    }

    public float getFillRatio() {
        return this.blockEntity.getFillRatio();
    }

    @Override
    public boolean method_7604(class_1657 player, int buttonId) {
        if (player.field_6002.field_9236) {
            return true;
        }
        if (buttonId == BUTTON_TOGGLE_OUTPUT) {
            this.blockEntity.setOutputEnabled(!this.blockEntity.isOutputEnabled());
            return true;
        }
        if (buttonId == BUTTON_CLEAR_FLUID) {
            this.blockEntity.clearFluid();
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
}
