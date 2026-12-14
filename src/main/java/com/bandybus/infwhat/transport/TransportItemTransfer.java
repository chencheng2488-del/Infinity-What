package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block item transfer for a linked node pair.
 *
 * <p>No global item buffer in Phase 1: Input/Mixed containers on one side are extracted and
 * inserted into Output/Mixed containers on the other side. Insertion is simulated before the
 * actual extract; leftovers are returned to the source slot.</p>
 */
public final class TransportItemTransfer {

    private static final int DEFAULT_ITEM_RATE = 8;

    private TransportItemTransfer() {
    }

    public static void tick(ServerLevel level, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isLoaded(secondPos)) {
            return;
        }
        BlockEntity secondEntity = level.getBlockEntity(secondPos);
        if (!(secondEntity instanceof TransportNodeBlockEntity second)) {
            return;
        }
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        transferDirection(level, first, second);
        transferDirection(level, second, first);
    }

    private static void transferDirection(ServerLevel level, TransportNodeBlockEntity source,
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
                    var id = ForgeRegistries.ITEMS.getKey(available.getItem()).toString();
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
                    int slotsLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, slotsLeft));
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

    private static List<Container> containers(ServerLevel level, TransportNodeBlockEntity node,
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
            BlockEntity be = level.getBlockEntity(pos);
            if (be == null) {
                continue;
            }
            IItemHandler handler = findHandler(be);
            if (handler != null) {
                result.add(new Container(pos, handler));
            }
        }
        return result;
    }

    private static IItemHandler findHandler(BlockEntity be) {
        IItemHandler direct = be.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            IItemHandler sided = be.getCapability(CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, side).orElse(null);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private record Container(BlockPos pos, IItemHandler handler) {
    }
}
