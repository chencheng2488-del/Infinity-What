package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.InfSuperBrewingStandBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Three infinite potion bottles and one consumed ingredient slot. */
public class InfSuperBrewingStandMenu extends AbstractContainerMenu {
    public static final int INGREDIENT_SLOT = 39;
    public static final int TRANSFORM_SLOT = 40;
    public static final int ESSENCE_SLOT = 41;
    public static final int MIX_INPUT_A_SLOT = 42;
    public static final int MIX_INPUT_B_SLOT = 43;
    public static final int MIX_OUTPUT_SLOT = 44;
    private final InfSuperBrewingStandBlockEntity blockEntity;
    private final Level level;
    private final Container bottleContainer = new Container() {
        @Override
        public int getContainerSize() {
            return 3;
        }

        @Override
        public boolean isEmpty() {
            return false;
        }

        @Override
        public ItemStack getItem(int index) {
            return blockEntity.getBottle(index);
        }

        @Override
        public ItemStack removeItem(int index, int amount) {
            return blockEntity.takeBottle(index, amount);
        }

        @Override
        public ItemStack removeItemNoUpdate(int index) {
            return blockEntity.takeBottle(index, 1);
        }

        @Override
        public void setItem(int index, ItemStack stack) {
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    };

    public InfSuperBrewingStandMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public InfSuperBrewingStandMenu(int containerId, Inventory inventory, BlockEntity blockEntity) {
        super(ModMenuTypes.INF_SUPER_BREWING_STAND.get(), containerId);
        this.blockEntity = (InfSuperBrewingStandBlockEntity) blockEntity;
        this.level = inventory.player.level();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 142));
        }
        for (int i = 0; i < 3; i++) {
            addSlot(new InfiniteBottleSlot(i, 52 + i * 18, 35));
        }
        addSlot(new SlotItemHandler(this.blockEntity.getIngredientHandler(), 0, 112, 22));
        if (this.blockEntity.tier() >= 2) {
            addSlot(new SlotItemHandler(this.blockEntity.getTransformInput(), 0, 140, 22));
            addSlot(new SlotItemHandler(this.blockEntity.getFormEssence(), 0, 140, 52));
        }
        if (this.blockEntity.tier() >= 3) {
            addSlot(new SlotItemHandler(this.blockEntity.getMixInputA(), 0, 8, 16));
            addSlot(new SlotItemHandler(this.blockEntity.getMixInputB(), 0, 30, 16));
            addSlot(new SlotItemHandler(this.blockEntity.getMixOutput(), 0, 52, 16) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return false;
                }
            });
        }
    }

    private final class InfiniteBottleSlot extends Slot {
        private InfiniteBottleSlot(int index, int x, int y) {
            super(bottleContainer, index, x, y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return false;
        }

        @Override
        public ItemStack remove(int amount) {
            return blockEntity.takeBottle(getContainerSlot(), amount);
        }
    }

    public InfSuperBrewingStandBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        ContainerLevelAccess access = ContainerLevelAccess.create(level, blockEntity.getBlockPos());
        return stillValid(access, player, ModBlocks.INF_SUPER_BREWING_STAND.get())
                || stillValid(access, player, ModBlocks.INF_SUPER_BREWING_STAND_II.get())
                || stillValid(access, player, ModBlocks.INF_SUPER_BREWING_STAND_III.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        if (index >= 36 && index < INGREDIENT_SLOT) {
            return ItemStack.EMPTY;
        }
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index >= INGREDIENT_SLOT) {
            if (!moveItemStackTo(stack, 0, 36, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, INGREDIENT_SLOT, INGREDIENT_SLOT + 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
