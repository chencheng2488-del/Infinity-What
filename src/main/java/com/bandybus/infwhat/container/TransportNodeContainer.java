package com.bandybus.infwhat.container;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.World;

/** Slotless server container for the Transport Node GUI. */
public class TransportNodeContainer extends Container {

    private final BlockPosLite nodePos;
    private final World world;

    public TransportNodeContainer(InventoryPlayer inventory, BlockPosLite nodePos, World world) {
        this.nodePos = nodePos;
        this.world = world;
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
