package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.InfEnergyGeneratorBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.items.SlotItemHandler;

/** Player inventory plus the single charge slot. */
public class InfEnergyGeneratorMenu extends AbstractContainerMenu {
    public static final int CHARGE_SLOT = 36;
    public static final int CHARGE_X = 80;
    public static final int CHARGE_Y = 35;
    private final InfEnergyGeneratorBlockEntity blockEntity;
    private final Level level;

    public InfEnergyGeneratorMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, inventory.player.level().getBlockEntity(data.readBlockPos()));
    }

    public InfEnergyGeneratorMenu(int containerId, Inventory inventory, BlockEntity blockEntity) {
        super(ModMenuTypes.INF_ENERGY_GENERATOR.get(), containerId);
        this.blockEntity = (InfEnergyGeneratorBlockEntity) blockEntity;
        this.level = inventory.player.level();
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, 120 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlot(new Slot(inventory, col, 8 + col * 18, 178));
        }
        addSlot(new SlotItemHandler(this.blockEntity.getChargeHandler(), 0, CHARGE_X, CHARGE_Y));
    }

    public InfEnergyGeneratorBlockEntity getBlockEntity() {
        return blockEntity;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, blockEntity.getBlockPos()),
                player, ModBlocks.INF_ENERGY_GENERATOR.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == CHARGE_SLOT) {
            if (!moveItemStackTo(stack, 0, 36, false)) {
                return ItemStack.EMPTY;
            }
        } else if (!moveItemStackTo(stack, CHARGE_SLOT, CHARGE_SLOT + 1, false)) {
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
