package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Slotless menu for the Transport Node GUI. */
public class TransportNodeMenu extends AbstractContainerMenu {

    private final BlockPos nodePos;
    private final Level level;

    public TransportNodeMenu(int containerId, Inventory inventory, FriendlyByteBuf data) {
        this(containerId, inventory, data.readBlockPos());
    }

    public TransportNodeMenu(int containerId, Inventory inventory, BlockPos nodePos) {
        super(ModMenuTypes.TRANSPORT_NODE.get(), containerId);
        this.nodePos = nodePos;
        this.level = inventory.player.getLevel();
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(level, nodePos), player,
                ModBlocks.TRANSPORT_NODE.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
