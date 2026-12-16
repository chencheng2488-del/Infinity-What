package com.bandybus.infwhat.container;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Slotless server container for the Transport Node GUI. */
public class TransportNodeContainer extends Container {

    private final BlockPos nodePos;
    private final World world;

    public TransportNodeContainer(InventoryPlayer inventory, BlockPos nodePos, World world) {
        this.nodePos = nodePos;
        this.world = world;
        // Keep the GUI visually slotless, but register the player's inventory
        // slots; vanilla resolves the held item through getSlotFromInventory()
        // when a block-use packet arrives while this container is open.
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                addSlotToContainer(new Slot(inventory, col + row * 9 + 9,
                        -1000 + col * 18, -1000 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            addSlotToContainer(new Slot(inventory, col,
                    -1000 + col * 18, -1000 + 3 * 18));
        }
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return world != null
                && world.getBlockState(nodePos).getBlock() == ModBlocks.TRANSPORT_NODE
                && playerIn.getDistanceSq(nodePos) <= 64.0D;
    }
}
