package com.bandybus.infwhat.transport;

import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.class_2338;
import net.minecraft.class_2378;
import net.minecraft.class_2586;
import net.minecraft.class_3218;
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

    public static void tick(class_3218 level, TransportNodeBlockEntity first) {
        class_2338 secondPos = first.linkPos();
        if (secondPos == null || !level.method_8477(secondPos)) {
            return;
        }
        class_2586 secondEntity = level.method_8321(secondPos);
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

    private static void transferDirection(class_3218 level, TransportNodeBlockEntity source,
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
                    String id = class_2378.field_11142.method_10221(variant.getItem()).toString();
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

    private static List<Container> containers(class_3218 level, TransportNodeBlockEntity node,
                                               boolean source) {
        List<Container> result = new ArrayList<>();
        for (Map.Entry<class_2338, NodeState> entry : node.states().entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match) {
                continue;
            }
            class_2338 pos = entry.getKey();
            if (!level.method_8477(pos)) {
                continue;
            }
            class_2586 be = level.method_8321(pos);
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
        final class_2338 pos;
        final Storage<ItemVariant> handler;

        Container(class_2338 pos, Storage<ItemVariant> handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
