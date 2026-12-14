package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.item.ItemStack;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.IWorldPosCallable;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Slotless menu for the Transport Node GUI. */
public class TransportNodeMenu extends Container {

    private final BlockPos nodePos;
    private final World level;

    public TransportNodeMenu(int containerId, PlayerInventory inventory, PacketBuffer data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public TransportNodeMenu(int containerId, PlayerInventory inventory, BlockPos nodePos) {
        super(ModMenuTypes.TRANSPORT_NODE.get(), containerId);
        this.nodePos = nodePos;
        this.level = inventory.player.level;
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return stillValid(IWorldPosCallable.create(this.level, this.nodePos), player,
                ModBlocks.TRANSPORT_NODE.get());
    }

    @Override
    public ItemStack quickMoveStack(PlayerEntity player, int index) {
        return ItemStack.EMPTY;
    }
}
