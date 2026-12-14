package com.bandybus.infwhat.transport;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block item transfer for a linked node pair.
 *
 * <p>No global item buffer: Input/Mixed containers on one side are extracted and inserted
 * into Output/Mixed containers on the other side. The Fabric Transfer API versions of Forge's
 * "simulate then execute" calls are transactions: every candidate move is extracted, inserted
 * and the remainder returned to the source inside one transaction, which is only committed when
 * the sink actually accepted something. That keeps the Forge guarantee that a failed move
 * cannot duplicate or void items.</p>
 */
public final class TransportItemTransfer {

    private TransportItemTransfer() {
    }

    public static void tick(ServerLevel level, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isLoaded(secondPos)) {
            return;
        }
        BlockEntity secondEntity = level.getBlockEntity(secondPos);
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

    private static void transferDirection(ServerLevel level, TransportNodeBlockEntity source,
                                          TransportNodeBlockEntity sink) {
        List<Container> sources = containers(level, source, true);
        List<Container> sinks = containers(level, sink, false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }

        long rate = Math.max(1, source.itemRate());
        for (Container from : sources) {
            // Snapshot the views: the transaction below mutates the storage during iteration.
            List<StorageView<ItemVariant>> views = new ArrayList<>();
            for (StorageView<ItemVariant> view : from.handler.iterable(null)) {
                if (!view.isResourceBlank() && view.getAmount() > 0L) {
                    views.add(view);
                }
            }
            for (StorageView<ItemVariant> view : views) {
                ItemVariant variant = view.getResource();
                if (variant.isBlank()) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    String id = Registry.ITEM.getKey(variant.getItem()).toString();
                    if (!source.itemFilter().contains(id)) {
                        continue;
                    }
                }
                long available = Math.min(rate, view.getAmount());
                if (available <= 0L) {
                    continue;
                }
                long simulated;
                try (Transaction transaction = Transaction.openOuter()) {
                    simulated = from.handler.extract(variant, available, transaction);
                }
                if (simulated <= 0L) {
                    continue;
                }
                long remaining = simulated;
                int start = source.transferCursor() % Math.max(1, sinks.size());
                for (int k = 0; k < sinks.size() && remaining > 0L; k++) {
                    Container to = sinks.get((start + k) % sinks.size());
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    long slotsLeft = Math.max(1, sinks.size() - k);
                    long share = Math.max(1L, remaining / slotsLeft);
                    long request = Math.min(share, remaining);
                    try (Transaction transaction = Transaction.openOuter()) {
                        long extracted = from.handler.extract(variant, request, transaction);
                        if (extracted <= 0L) {
                            continue;
                        }
                        long inserted = to.handler.insert(variant, extracted, transaction);
                        long leftover = extracted - inserted;
                        if (leftover > 0L) {
                            long returned = from.handler.insert(variant, leftover, transaction);
                            if (returned < leftover) {
                                // Cannot hand the remainder back to its source: abort the whole
                                // move so the sink insert is rolled back as well.
                                continue;
                            }
                        }
                        if (inserted > 0L) {
                            transaction.commit();
                            remaining -= inserted;
                            source.advanceTransferCursor();
                        }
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
            Storage<ItemVariant> handler = ContainerAccess.item(be);
            if (handler != null) {
                result.add(new Container(pos, handler));
            }
        }
        return result;
    }

    private static final class Container {
        final BlockPos pos;
        final Storage<ItemVariant> handler;

        Container(BlockPos pos, Storage<ItemVariant> handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
