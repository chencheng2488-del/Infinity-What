package com.bandybus.infwhat.menu;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.inventory.container.Container;
import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;

/** Slotless 1.16.5 Transport Node menu. */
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
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new net.minecraft.inventory.container.Slot(inventory,
                        col + row * 9 + 9, 8 + col * 18, 84 + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new net.minecraft.inventory.container.Slot(inventory, col, 8 + col * 18, 142));
        }
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    @Override
    public boolean stillValid(PlayerEntity player) {
        return level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity
                && player.distanceToSqr(nodePos.getX() + 0.5, nodePos.getY() + 0.5,
                nodePos.getZ() + 0.5) <= 64.0;
    }

    @Override
    public boolean clickMenuButton(PlayerEntity player, int id) {
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity)) {
            return false;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(nodePos);
        if (node.owner() != null && !node.owner().equals(player.getUUID())
                && !player.hasPermissions(2)) {
            return false;
        }
        switch (id) {
            case 0:
                node.setRadius(node.radius() - 1);
                return true;
            case 1:
                node.setRadius(node.radius() + 1);
                return true;
            case 2:
                node.reverseAll();
                return true;
            case 3:
                if (level instanceof net.minecraft.world.server.ServerWorld) {
                    node.scanContainers((net.minecraft.world.server.ServerWorld) level);
                }
                return true;
            default:
                return false;
        }
    }
}
