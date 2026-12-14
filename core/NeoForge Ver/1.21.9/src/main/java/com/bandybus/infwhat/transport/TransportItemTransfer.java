package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block item transfer for a linked node pair.
 *
 * <p>No global item buffer in Phase 1: Input/Mixed containers on one side are extracted and
 * inserted into Output/Mixed containers on the other side. Insertion and extraction happen in
 * one transfer transaction; if the extraction does not match the accepted amount the whole
 * transaction is rolled back, so items are never duplicated or voided.</p>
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
            for (int slot = 0; slot < from.handler.size(); slot++) {
                ItemResource resource = from.handler.getResource(slot);
                if (resource.isEmpty()) {
                    continue;
                }
                long stored = from.handler.getAmountAsLong(slot);
                if (stored <= 0L) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    var id = BuiltInRegistries.ITEM.getKey(resource.getItem()).toString();
                    if (!source.itemFilter().contains(id)) {
                        continue;
                    }
                }
                int remaining = (int) Math.min(stored, Math.max(1, source.itemRate()));
                if (remaining <= 0) {
                    continue;
                }
                int start = source.transferCursor() % Math.max(1, sinks.size());
                for (int k = 0; k < sinks.size() && remaining > 0; k++) {
                    Container to = sinks.get((start + k) % sinks.size());
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int slotsLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, slotsLeft));
                    int request = Math.min(share, remaining);
                    int moved = 0;
                    try (Transaction transaction = Transaction.open(null)) {
                        int accepted = to.handler.insert(resource, request, transaction);
                        if (accepted > 0) {
                            int extracted = from.handler.extract(slot, resource, accepted, transaction);
                            if (extracted == accepted) {
                                transaction.commit();
                                moved = accepted;
                            }
                        }
                    }
                    if (moved > 0) {
                        remaining -= moved;
                        source.advanceTransferCursor();
                    }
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
            ResourceHandler<ItemResource> handler = findHandler(level, pos);
            if (handler != null) {
                result.add(new Container(pos, handler));
            }
        }
        return result;
    }

    private static ResourceHandler<ItemResource> findHandler(ServerLevel level, BlockPos pos) {
        ResourceHandler<ItemResource> direct = level.getCapability(Capabilities.Item.BLOCK, pos, null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            ResourceHandler<ItemResource> sided = level.getCapability(Capabilities.Item.BLOCK, pos, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private record Container(BlockPos pos, ResourceHandler<ItemResource> handler) {
    }
}
