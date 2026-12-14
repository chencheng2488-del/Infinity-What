package com.bandybus.infwhat.transport;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block fluid transfer for a linked pair.
 *
 * <p>On 1.16.5 the Infinity generators store FluidVariant amounts directly in millibuckets
 * (this branch has no FluidStack and no droplet conversion), so the node and the storage use
 * the same unit here.</p>
 */
public final class TransportFluidTransfer {

    private TransportFluidTransfer() {
    }

    public static void tick(ServerLevel level, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isLoaded(secondPos)) {
            return;
        }
        if (!(level.getBlockEntity(secondPos) instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity second = (TransportNodeBlockEntity) level.getBlockEntity(secondPos);
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        if (!first.fluidEnabled() || !second.fluidEnabled()) {
            return;
        }
        transfer(level, first, second);
        transfer(level, second, first);
    }

    private static void transfer(ServerLevel level, TransportNodeBlockEntity source,
                                 TransportNodeBlockEntity sink) {
        List<Container> sources = containers(level, source.fluidStates(), true);
        List<Container> sinks = containers(level, sink.fluidStates(), false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }
        // 1.16.5 generators expose fluid amounts in millibuckets (there is no FluidStack/droplet
        // conversion in this branch), so the node rate is compared directly in mB.
        long rate = Math.max(1, source.fluidRate());
        for (Container from : sources) {
            List<StorageView<FluidVariant>> views = new ArrayList<>();
            for (StorageView<FluidVariant> view : from.handler.iterable(null)) {
                if (!view.isResourceBlank() && view.getAmount() > 0L) {
                    views.add(view);
                }
            }
            for (StorageView<FluidVariant> view : views) {
                FluidVariant variant = view.getResource();
                if (variant.isBlank()) {
                    continue;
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
                        long drained = from.handler.extract(variant, request, transaction);
                        if (drained <= 0L) {
                            continue;
                        }
                        long filled = to.handler.insert(variant, drained, transaction);
                        long leftover = drained - filled;
                        if (leftover > 0L) {
                            long returned = from.handler.insert(variant, leftover, transaction);
                            if (returned < leftover) {
                                // Never void fluid; abort if the remainder cannot go home.
                                continue;
                            }
                        }
                        if (filled > 0L) {
                            transaction.commit();
                            remaining -= filled;
                            source.advanceTransferCursor();
                        }
                    }
                }
            }
        }
    }

    private static List<Container> containers(ServerLevel level, Map<BlockPos, NodeState> states,
                                               boolean source) {
        List<Container> result = new ArrayList<>();
        for (Map.Entry<BlockPos, NodeState> entry : states.entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match || !level.isLoaded(entry.getKey())) {
                continue;
            }
            BlockEntity be = level.getBlockEntity(entry.getKey());
            if (be == null) {
                continue;
            }
            Storage<FluidVariant> handler = ContainerAccess.fluid(be);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static final class Container {
        final BlockPos pos;
        final Storage<FluidVariant> handler;

        Container(BlockPos pos, Storage<FluidVariant> handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
