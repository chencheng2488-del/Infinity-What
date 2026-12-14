package com.bandybus.infwhat.container;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.StorageControllerTileEntity;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.ICrafting;

/**
 * Slotless status container for the Storage Controller.
 *
 * <p>1.12.2 has no {@code IIntArray}; the read-only counters travel as window properties
 * (SPacketWindowProperty), written by {@link #detectAndSendChanges()} and read through
 * {@link #updateProgressBar(int, int)} on the client.</p>
 */
public class StorageControllerContainer extends Container {

    public static final int BUTTON_RESCAN = 0;
    private static final int DATA_COUNT = StorageControllerTileEntity.dataCount();

    private final StorageControllerTileEntity tile;
    private final boolean clientSide;
    private final int[] lastSent = new int[DATA_COUNT];
    private final int[] clientData = new int[DATA_COUNT];

    public StorageControllerContainer(InventoryPlayer inventory, StorageControllerTileEntity tile) {
        this.tile = tile;
        this.clientSide = tile.getWorld() != null && tile.getWorld().isRemote;
    }

    public StorageControllerTileEntity getTileEntity() {
        return tile;
    }

    public int getData(int index) {
        if (clientSide) {
            return index >= 0 && index < clientData.length ? clientData[index] : 0;
        }
        return tile == null ? 0 : tile.getData(index);
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        if (tile == null || tile.getWorld() == null) {
            return false;
        }
        return tile.getWorld().getBlockId(tile.xCoord, tile.yCoord, tile.zCoord)
                == ModBlocks.STORAGE_CONTROLLER.blockID
                && playerIn.getDistanceSq(tile.xCoord + 0.5D, tile.yCoord + 0.5D,
                tile.zCoord + 0.5D) <= 64.0D;
    }

    @Override
    public void detectAndSendChanges() {
        super.detectAndSendChanges();
        if (clientSide || tile == null) {
            return;
        }
        for (int i = 0; i < DATA_COUNT; i++) {
            int value = tile.getData(i);
            if (value != lastSent[i]) {
                lastSent[i] = value;
                for (Object listenerObject : crafters) {
                    ((ICrafting) listenerObject).sendProgressBarUpdate(this, i, value);
                }
            }
        }
    }

    @Override
    public void updateProgressBar(int id, int data) {
        if (id >= 0 && id < clientData.length) {
            clientData[id] = data;
        }
    }

    @Override
    public boolean enchantItem(EntityPlayer playerIn, int id) {
        if (id == BUTTON_RESCAN && tile != null && !clientSide) {
            tile.requestRescan();
            detectAndSendChanges();
            return true;
        }
        return false;
    }
}
