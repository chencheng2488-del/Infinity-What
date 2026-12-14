package com.bandybus.infwhat.transport;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block FE transfer for a linked pair.
 *
 * <p>Uses the isolated {@link EnergyAccess} adapter (Team Reborn Energy) because Fabric API has
 * no energy API. The handler probing and transfer order mirror the Forge original.</p>
 */
public final class TransportEnergyTransfer {

    private TransportEnergyTransfer() {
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
        if (!first.energyEnabled() || !second.energyEnabled()) {
            return;
        }
        transfer(level, first, second);
        transfer(level, second, first);
    }

    private static void transfer(ServerLevel level, TransportNodeBlockEntity source,
                                 TransportNodeBlockEntity sink) {
        List<Container> sources = containers(level, source.energyStates(), true);
        List<Container> sinks = containers(level, sink.energyStates(), false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }
        long rate = Math.max(1, source.energyRate());
        for (Container from : sources) {
            long available;
            try (Transaction transaction = Transaction.openOuter()) {
                available = from.handler.extract(rate, transaction);
            }
            if (available <= 0L) {
                continue;
            }
            long remaining = available;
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
                    long extracted = from.handler.extract(request, transaction);
                    if (extracted <= 0L) {
                        continue;
                    }
                    long received = to.handler.insert(extracted, transaction);
                    long leftover = extracted - received;
                    if (leftover > 0L) {
                        long returned = from.handler.insert(leftover, transaction);
                        if (returned < leftover) {
                            continue;
                        }
                    }
                    if (received > 0L) {
                        transaction.commit();
                        remaining -= received;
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
            EnergyStorage handler = EnergyAccess.findHandler(be, source);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private record Container(BlockPos pos, EnergyStorage handler) {
    }
}
