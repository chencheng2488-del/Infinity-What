package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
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

    private static final int MAX_PER_SLOT = 8;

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
                ItemStack available = from.handler.extractItem(slot, MAX_PER_SLOT, true);
                if (available.isEmpty()) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    var id = BuiltInRegistries.ITEM.getKey(available.getItem()).toString();
                    if (!source.itemFilter().contains(id)) {
                        continue;
                    }
                }
                for (Container to : sinks) {
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int targetSlot = -1;
                    int accepted = 0;
                    for (int toSlot = 0; toSlot < to.handler.getSlots(); toSlot++) {
                        ItemStack remainder = to.handler.insertItem(toSlot, available, true);
                        int canAccept = available.getCount() - remainder.getCount();
                        if (canAccept > 0) {
                            targetSlot = toSlot;
                            accepted = canAccept;
                            break;
                        }
                    }
                    if (targetSlot < 0) {
                        continue;
                    }
                    ItemStack extracted = from.handler.extractItem(slot, accepted, false);
                    if (extracted.isEmpty()) {
                        continue;
                    }
                    ItemStack left = to.handler.insertItem(targetSlot, extracted, false);
                    if (!left.isEmpty()) {
                        from.handler.insertItem(slot, left, false);
                    }
                    break;
                }
            }
        }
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
            be.getCapability(ForgeCapabilities.ITEM_HANDLER, null).ifPresent(handler ->
                    result.add(new Container(pos, handler)));
        }
        return result;
    }

    private record Container(BlockPos pos, IItemHandler handler) {
    }
}
