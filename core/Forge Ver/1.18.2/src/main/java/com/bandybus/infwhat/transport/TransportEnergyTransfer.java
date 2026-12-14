package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block FE transfer for a linked pair. */
public final class TransportEnergyTransfer {

    private static final int DEFAULT_ENERGY_RATE = 1000;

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
        for (Container from : sources) {
            int available = from.handler.extractEnergy(Math.max(1, source.energyRate()), true);
            if (available <= 0) {
                continue;
            }
            int remaining = available;
            int start = source.transferCursor() % Math.max(1, sinks.size());
            for (int k = 0; k < sinks.size() && remaining > 0; k++) {
                Container to = sinks.get((start + k) % sinks.size());
                if (to.pos.equals(from.pos)) {
                    continue;
                }
                int slotsLeft = sinks.size() - k;
                int share = Math.max(1, remaining / Math.max(1, slotsLeft));
                int accepted = to.handler.receiveEnergy(Math.min(share, remaining), true);
                if (accepted <= 0) {
                    continue;
                }
                int extracted = from.handler.extractEnergy(accepted, false);
                if (extracted <= 0) {
                    continue;
                }
                int received = to.handler.receiveEnergy(extracted, false);
                if (received < extracted) {
                    from.handler.receiveEnergy(extracted - received, false);
                }
                remaining -= received;
                source.advanceTransferCursor();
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
            IEnergyStorage handler = findHandler(be, source);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static IEnergyStorage findHandler(BlockEntity be, boolean source) {
        // Some blocks expose canExtract/canReceive on the null-side facade but the facade
        // accepts/returns 0. Test an actual unit before accepting a handler (SFM-style proxy
        // probing); otherwise a Mekanism energy cube is selected but never moves FE.
        for (Direction side : Direction.values()) {
            IEnergyStorage sided = be.getCapability(CapabilityEnergy.ENERGY, side).orElse(null);
            if (works(sided, source)) {
                return sided;
            }
        }
        IEnergyStorage direct = be.getCapability(CapabilityEnergy.ENERGY, null).orElse(null);
        if (works(direct, source)) {
            return direct;
        }
        return null;
    }

    private static boolean works(IEnergyStorage handler, boolean source) {
        if (handler == null) {
            return false;
        }
        return source ? handler.extractEnergy(1, true) > 0 : handler.receiveEnergy(1, true) > 0;
    }

    private record Container(BlockPos pos, IEnergyStorage handler) {
    }
}
