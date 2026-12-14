package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.StorageControllerBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.IIntArray;
import net.minecraft.util.IntArray;
import net.minecraft.util.IWorldPosCallable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Slotless status menu for the Storage Controller. */
public class StorageControllerMenu extends Container {

    public static final int BUTTON_RESCAN = 0;

    private final BlockPos pos;
    private final World level;
    private final StorageControllerBlockEntity controller;
    private final IIntArray data;

    public StorageControllerMenu(int id, PlayerInventory inventory, PacketBuffer buffer) {
        this(id, inventory, buffer.readBlockPos());
    }

    public StorageControllerMenu(int id, PlayerInventory inventory, BlockPos pos) {
        super(ModMenuTypes.STORAGE_CONTROLLER.get(), id);
        this.pos = pos;
        this.level = inventory.player.level;
        TileEntity be = this.level.getBlockEntity(pos);
        this.controller = be instanceof StorageControllerBlockEntity
                ? (StorageControllerBlockEntity) be : null;
        // The server-side data is a read-only view of the controller. The client needs a
        // mutable IIntArray so the synced data slots can actually write it; otherwise every
        // synced value would be dropped by the controller's no-op set().
        this.data = this.level.isClientSide || controller == null
                ? new IntArray(5) : controller.containerData();
        this.addDataSlots(this.data);
    }

    public BlockPos pos() {
        return pos;
    }

    public StorageControllerBlockEntity controller() {
        return controller;
    }

    public IIntArray data() {
        return data;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return stillValid(IWorldPosCallable.create(this.level, this.pos), player,
                ModBlocks.STORAGE_CONTROLLER.get());
    }

    @Override
    public boolean clickMenuButton(PlayerEntity player, int id) {
        if (id == BUTTON_RESCAN && controller != null) {
            controller.requestRescan();
            broadcastChanges();
            return true;
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        return ItemStack.EMPTY;
    }
}
