package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block fluid transfer for a linked pair. */
public final class TransportFluidTransfer {

    private static final int DEFAULT_FLUID_RATE = 1000;

    private TransportFluidTransfer() {
    }

    public static void tick(ServerLevel level, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isLoaded(secondPos)) {
            return;
        }
        if (!(level.getBlockEntity(secondPos) instanceof TransportNodeBlockEntity second)) {
            return;
        }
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
        for (Container from : sources) {
            for (int tank = 0; tank < from.handler.size(); tank++) {
                FluidResource resource = from.handler.getResource(tank);
                if (resource.isEmpty()) {
                    continue;
                }
                long stored = from.handler.getAmountAsLong(tank);
                if (stored <= 0L) {
                    continue;
                }
                int remaining = (int) Math.min(stored, Math.max(1, source.fluidRate()));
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
                    try (Transaction transaction = Transaction.openRoot()) {
                        int accepted = to.handler.insert(resource, request, transaction);
                        if (accepted > 0) {
                            int extracted = from.handler.extract(tank, resource, accepted, transaction);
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
            ResourceHandler<FluidResource> handler = findHandler(level, entry.getKey());
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static ResourceHandler<FluidResource> findHandler(ServerLevel level, BlockPos pos) {
        ResourceHandler<FluidResource> direct = level.getCapability(Capabilities.Fluid.BLOCK, pos, null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            ResourceHandler<FluidResource> sided = level.getCapability(Capabilities.Fluid.BLOCK, pos, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private record Container(BlockPos pos, ResourceHandler<FluidResource> handler) {
    }
}
