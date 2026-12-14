package com.bandybus.infwhat.transport;

import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraftforge.common.ForgeDirection;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block item transfer for a linked pair (legacy IInventory version).
 *
 * <p>Forge 1.8.8 has no item-handler capability, so containers are addressed through
 * {@link IInventory}: extract with {@code decrStackSize}, insert with {@code setInventorySlotContents}
 * honouring {@code isItemValidForSlot} and the inventory stack limit.</p>
 */
public final class TransportItemTransfer {

    private TransportItemTransfer() {
    }

    public static void tick(WorldServer level, TransportNodeTileEntity first) {
        BlockPosLite secondPos = first.linkPos();
        if (secondPos == null || !level.blockExists(secondPos.getX(), secondPos.getY(), secondPos.getZ())) {
            return;
        }
        TileEntity secondEntity = level.getBlockTileEntity(secondPos.getX(), secondPos.getY(), secondPos.getZ());
        if (!(secondEntity instanceof TransportNodeTileEntity)) {
            return;
        }
        TransportNodeTileEntity second = (TransportNodeTileEntity) secondEntity;
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        transferDirection(level, first, second);
        transferDirection(level, second, first);
    }

    private static void transferDirection(WorldServer level, TransportNodeTileEntity source,
                                          TransportNodeTileEntity sink) {
        List<Container> sources = containers(level, source, true);
        List<Container> sinks = containers(level, sink, false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }
        for (Container from : sources) {
            for (int slot = 0; slot < from.inventory.getSizeInventory(); slot++) {
                ItemStack available = simulateExtract(from, slot, Math.max(1, source.itemRate()));
                if (available == null || available.stackSize <= 0) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    cpw.mods.fml.common.registry.GameRegistry.UniqueIdentifier uid =
                            cpw.mods.fml.common.registry.GameRegistry
                                    .findUniqueIdentifierFor(available.getItem());
                    String key = uid == null ? null : uid.modId + ":" + uid.name;
                    if (key == null || !source.itemFilter().contains(key)) {
                        continue;
                    }
                }
                int remaining = available.stackSize;
                int start = source.transferCursor() % Math.max(1, sinks.size());
                for (int k = 0; k < sinks.size() && remaining > 0; k++) {
                    Container to = sinks.get((start + k) % sinks.size());
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int sinksLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, sinksLeft));
                    ItemStack request = available.copy();
                    request.stackSize = Math.min(share, remaining);
                    int accepted = simulateAccepted(to, request);
                    if (accepted <= 0) {
                        continue;
                    }
                    ItemStack extracted = extract(from, slot, accepted);
                    if (extracted == null || extracted.stackSize <= 0) {
                        continue;
                    }
                    ItemStack left = insertInto(to, extracted);
                    if (left != null && left.stackSize > 0) {
                        insertInto(from, left);
                    }
                    remaining -= extracted.stackSize - (left == null ? 0 : left.stackSize);
                    source.advanceTransferCursor();
                }
            }
        }
    }

    private static ItemStack simulateExtract(Container from, int slot, int amount) {
        ItemStack stack = from.inventory.getStackInSlot(slot);
        if (stack == null || stack.stackSize <= 0) {
            return null;
        }
        ItemStack copy = stack.copy();
        copy.stackSize = Math.min(amount, stack.stackSize);
        return copy;
    }

    private static ItemStack extract(Container from, int slot, int amount) {
        ItemStack taken = from.inventory.decrStackSize(slot, amount);
        if (taken != null) {
            from.inventory.onInventoryChanged();
        }
        return taken;
    }

    private static int simulateAccepted(Container to, ItemStack stack) {
        for (int slot = 0; slot < to.inventory.getSizeInventory(); slot++) {
            if (!to.inventory.isItemValidForSlot(slot, stack)) {
                continue;
            }
            ItemStack existing = to.inventory.getStackInSlot(slot);
            int limit = Math.min(to.inventory.getInventoryStackLimit(), stack.getMaxStackSize());
            if (existing == null) {
                if (limit > 0) {
                    return Math.min(stack.stackSize, limit);
                }
            } else if (existing.isItemEqual(stack) && ItemStack.areItemStackTagsEqual(existing, stack)) {
                int space = limit - existing.stackSize;
                if (space > 0) {
                    return Math.min(stack.stackSize, space);
                }
            }
        }
        return 0;
    }

    private static ItemStack insertInto(Container to, ItemStack stack) {
        ItemStack remaining = stack.copy();
        for (int slot = 0; slot < to.inventory.getSizeInventory()
                && remaining.stackSize > 0; slot++) {
            if (!to.inventory.isItemValidForSlot(slot, remaining)) {
                continue;
            }
            ItemStack existing = to.inventory.getStackInSlot(slot);
            int limit = Math.min(to.inventory.getInventoryStackLimit(), remaining.getMaxStackSize());
            if (existing == null) {
                int move = Math.min(remaining.stackSize, limit);
                if (move <= 0) {
                    continue;
                }
                ItemStack put = remaining.copy();
                put.stackSize = move;
                to.inventory.setInventorySlotContents(slot, put);
                remaining.stackSize -= move;
            } else if (existing.isItemEqual(remaining)
                    && ItemStack.areItemStackTagsEqual(existing, remaining)) {
                int space = limit - existing.stackSize;
                int move = Math.min(remaining.stackSize, space);
                if (move <= 0) {
                    continue;
                }
                existing.stackSize += move;
                to.inventory.setInventorySlotContents(slot, existing);
                remaining.stackSize -= move;
            }
        }
        if (remaining.stackSize <= 0) {
            return null;
        }
        return remaining;
    }

    private static List<Container> containers(WorldServer level, TransportNodeTileEntity node,
                                               boolean source) {
        List<Container> result = new ArrayList<Container>();
        for (Map.Entry<BlockPosLite, NodeState> entry : node.states().entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match) {
                continue;
            }
            BlockPosLite pos = entry.getKey();
            if (!level.blockExists(pos.getX(), pos.getY(), pos.getZ())) {
                continue;
            }
            TileEntity tileEntity = level.getBlockTileEntity(pos.getX(), pos.getY(), pos.getZ());
            if (tileEntity instanceof IInventory) {
                result.add(new Container(pos, (IInventory) tileEntity));
            }
        }
        return result;
    }

    private static final class Container {
        private final BlockPosLite pos;
        private final IInventory inventory;

        private Container(BlockPosLite pos, IInventory inventory) {
            this.pos = pos;
            this.inventory = inventory;
        }
    }
}
