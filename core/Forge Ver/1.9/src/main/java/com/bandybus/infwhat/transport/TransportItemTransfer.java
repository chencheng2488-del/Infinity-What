package com.bandybus.infwhat.transport;

import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block item transfer for a linked node pair (1.12.2 port).
 *
 * <p>No global item buffer: Input/Mixed containers on one side are extracted and inserted
 * into Output/Mixed containers on the other side. Insertion is simulated before the actual
 * extract; leftovers are returned to the source slot.</p>
 */
public final class TransportItemTransfer {

    private TransportItemTransfer() {
    }

    public static void tick(WorldServer level, TransportNodeTileEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isBlockLoaded(secondPos)) {
            return;
        }
        TileEntity secondEntity = level.getTileEntity(secondPos);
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
            for (int slot = 0; slot < from.handler.getSlots(); slot++) {
                ItemStack available = from.handler.extractItem(slot,
                        Math.max(1, source.itemRate()), true);
                if (available == null || available.stackSize <= 0) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    ResourceLocation key = (ResourceLocation) Item.REGISTRY.getNameForObject(
                            available.getItem());
                    if (key == null || !source.itemFilter().contains(key.toString())) {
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
                    ItemStack extracted = from.handler.extractItem(slot, accepted, false);
                    if (extracted == null || extracted.stackSize <= 0) {
                        continue;
                    }
                    ItemStack left = insertInto(to, extracted);
                    if (left != null && left.stackSize > 0) {
                        from.handler.insertItem(slot, left, false);
                    }
                    remaining -= extracted.stackSize - (left == null ? 0 : left.stackSize);
                    source.advanceTransferCursor();
                }
            }
        }
    }

    private static int simulateAccepted(Container to, ItemStack stack) {
        for (int toSlot = 0; toSlot < to.handler.getSlots(); toSlot++) {
            ItemStack remainder = to.handler.insertItem(toSlot, stack, true);
            int accepted = stack.stackSize - (remainder == null ? 0 : remainder.stackSize);
            if (accepted > 0) {
                return accepted;
            }
        }
        return 0;
    }

    private static ItemStack insertInto(Container to, ItemStack stack) {
        ItemStack remaining = stack;
        for (int toSlot = 0; toSlot < to.handler.getSlots() && remaining != null
                && remaining.stackSize > 0; toSlot++) {
            remaining = to.handler.insertItem(toSlot, remaining, false);
        }
        return remaining;
    }

    private static List<Container> containers(WorldServer level, TransportNodeTileEntity node,
                                               boolean source) {
        List<Container> result = new ArrayList<Container>();
        for (Map.Entry<BlockPos, NodeState> entry : node.states().entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match) {
                continue;
            }
            BlockPos pos = entry.getKey();
            if (!level.isBlockLoaded(pos)) {
                continue;
            }
            TileEntity tileEntity = level.getTileEntity(pos);
            if (tileEntity == null) {
                continue;
            }
            IItemHandler handler = findHandler(tileEntity);
            if (handler != null) {
                result.add(new Container(pos, handler));
            }
        }
        return result;
    }

    private static IItemHandler findHandler(TileEntity tileEntity) {
        IItemHandler direct = tileEntity.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null);
        if (direct != null) {
            return direct;
        }
        for (EnumFacing side : EnumFacing.values()) {
            IItemHandler sided = tileEntity.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private static final class Container {
        private final BlockPos pos;
        private final IItemHandler handler;

        private Container(BlockPos pos, IItemHandler handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
