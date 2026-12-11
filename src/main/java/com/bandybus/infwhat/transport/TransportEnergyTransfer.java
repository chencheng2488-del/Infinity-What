package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block FE transfer for a linked pair. */
public final class TransportEnergyTransfer {

    private static final int MAX_FE = 1000;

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
        transfer(level, first, second);
        transfer(level, second, first);
    }

    private static void transfer(ServerLevel level, TransportNodeBlockEntity source,
                                 TransportNodeBlockEntity sink) {
        List<Container> sources = containers(level, source.energyStates(), true);
        List<Container> sinks = containers(level, sink.energyStates(), false);
        for (Container from : sources) {
            int available = from.handler.extractEnergy(MAX_FE, true);
            if (available <= 0) {
                continue;
            }
            for (Container to : sinks) {
                if (to.pos.equals(from.pos)) {
                    continue;
                }
                int accepted = to.handler.receiveEnergy(available, true);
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
                break;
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
            IEnergyStorage handler = findHandler(be);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static IEnergyStorage findHandler(BlockEntity be) {
        IEnergyStorage direct = be.getCapability(ForgeCapabilities.ENERGY, null).orElse(null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            IEnergyStorage sided = be.getCapability(ForgeCapabilities.ENERGY, side).orElse(null);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private record Container(BlockPos pos, IEnergyStorage handler) {
    }
}
