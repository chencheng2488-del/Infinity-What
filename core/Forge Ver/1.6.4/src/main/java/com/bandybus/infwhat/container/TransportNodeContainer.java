package com.bandybus.infwhat.container;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.inventory.Slot;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.World;

/** Slotless server container for the Transport Node GUI. */
public class TransportNodeContainer extends Container {

    private final BlockPosLite nodePos;
    private final World world;

    public TransportNodeContainer(InventoryPlayer inventory, BlockPosLite nodePos, World world) {
        this.nodePos = nodePos;
        this.world = world;
        // Keep the slotless GUI visually unchanged, but register the player's
        // inventory slots so vanilla's held-item slot lookup cannot return null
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

    public BlockPosLite nodePos() {
        return nodePos;
    }

    @Override
    public boolean canInteractWith(EntityPlayer playerIn) {
        return world != null
                && world.getBlockId(nodePos.getX(), nodePos.getY(), nodePos.getZ())
                == ModBlocks.TRANSPORT_NODE.blockID
                && playerIn.getDistanceSq(nodePos.getX() + 0.5D, nodePos.getY() + 0.5D,
                nodePos.getZ() + 0.5D) <= 64.0D;
    }
}
