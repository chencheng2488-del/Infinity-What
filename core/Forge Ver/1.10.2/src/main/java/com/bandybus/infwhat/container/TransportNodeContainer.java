package com.bandybus.infwhat.container;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.InventoryPlayer;
import net.minecraft.inventory.Container;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Slotless server container for the Transport Node GUI. */
public class TransportNodeContainer extends Container {

    private final BlockPos nodePos;
    private final World world;

    public TransportNodeContainer(InventoryPlayer inventory, BlockPos nodePos, World world) {
        this.nodePos = nodePos;
        this.world = world;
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
