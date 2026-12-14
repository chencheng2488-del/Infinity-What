package com.bandybus.infwhat.transport;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block item transfer for a linked node pair.
 *
 * <p>No global item buffer: Input/Mixed containers on one side are extracted and inserted
 * into Output/Mixed containers on the other side. Insertion is simulated before the actual
 * extract; leftovers are returned to the source slot.</p>
 */
public final class TransportItemTransfer {

    private TransportItemTransfer() {
    }

    public static void tick(ServerWorld level, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isLoaded(secondPos)) {
            return;
        }
        TileEntity secondEntity = level.getBlockEntity(secondPos);
        if (!(secondEntity instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity second = (TransportNodeBlockEntity) secondEntity;
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        transferDirection(level, first, second);
        transferDirection(level, second, first);
    }

    private static void transferDirection(ServerWorld level, TransportNodeBlockEntity source,
                                          TransportNodeBlockEntity sink) {
        List<Container> sources = containers(level, source, true);
        List<Container> sinks = containers(level, sink, false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }

        for (Container from : sources) {
            for (int slot = 0; slot < from.handler.getSlots(); slot++) {
                ItemStack available = from.handler.extractItem(slot, Math.max(1, source.itemRate()), true);
                if (available.isEmpty()) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    String id = ForgeRegistries.ITEMS.getKey(available.getItem()).toString();
                    if (!source.itemFilter().contains(id)) {
                        continue;
                    }
                }
                int remaining = available.getCount();
                int start = source.transferCursor() % Math.max(1, sinks.size());
                for (int k = 0; k < sinks.size() && remaining > 0; k++) {
                    Container to = sinks.get((start + k) % sinks.size());
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int sinksLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, sinksLeft));
                    ItemStack request = available.copy();
                    request.setCount(Math.min(share, remaining));
                    int accepted = simulateAccepted(to, request);
                    if (accepted <= 0) {
                        continue;
                    }
                    ItemStack extracted = from.handler.extractItem(slot, accepted, false);
                    if (extracted.isEmpty()) {
                        continue;
                    }
                    ItemStack left = insertInto(to, extracted);
                    if (!left.isEmpty()) {
                        from.handler.insertItem(slot, left, false);
                    }
                    remaining -= extracted.getCount() - left.getCount();
                    source.advanceTransferCursor();
                }
            }
        }
    }

    private static int simulateAccepted(Container to, ItemStack stack) {
        for (int toSlot = 0; toSlot < to.handler.getSlots(); toSlot++) {
            ItemStack remainder = to.handler.insertItem(toSlot, stack, true);
            int accepted = stack.getCount() - remainder.getCount();
            if (accepted > 0) {
                return accepted;
            }
        }
        return 0;
    }

    private static ItemStack insertInto(Container to, ItemStack stack) {
        ItemStack remaining = stack;
        for (int toSlot = 0; toSlot < to.handler.getSlots() && !remaining.isEmpty(); toSlot++) {
            remaining = to.handler.insertItem(toSlot, remaining, false);
        }
        return remaining;
    }

    private static List<Container> containers(ServerWorld level, TransportNodeBlockEntity node,
                                               boolean source) {
        List<Container> result = new ArrayList<>();
        for (Map.Entry<BlockPos, NodeState> entry : node.states().entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match) {
                continue;
            }
            BlockPos pos = entry.getKey();
            if (!level.isLoaded(pos)) {
                continue;
            }
            TileEntity tileEntity = level.getBlockEntity(pos);
            if (tileEntity == null) {
                continue;
            }
            ItemHandlerSource handler = findHandler(tileEntity);
            if (handler != null) {
                result.add(new Container(pos, handler.handler));
            }
        }
        return result;
    }

    private static ItemHandlerSource findHandler(TileEntity tileEntity) {
        IItemHandler direct = tileEntity.getCapability(
                CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);
        if (direct != null) {
            return new ItemHandlerSource(direct);
        }
        for (Direction side : Direction.values()) {
            IItemHandler sided = tileEntity.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).orElse(null);
            if (sided != null) {
                return new ItemHandlerSource(sided);
            }
        }
        return null;
    }

    private static final class ItemHandlerSource {
        private final IItemHandler handler;

        private ItemHandlerSource(IItemHandler handler) {
            this.handler = handler;
        }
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
