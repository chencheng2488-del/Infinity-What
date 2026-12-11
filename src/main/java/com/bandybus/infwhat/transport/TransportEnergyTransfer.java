package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block FE transfer for a linked pair (1.16.5). */
public final class TransportEnergyTransfer {

    private static final int MAX_FE = 1000;

    private TransportEnergyTransfer() {
    }

    public static void tick(ServerWorld world, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !world.isLoaded(secondPos)) {
            return;
        }
        TileEntity tile = world.getBlockEntity(secondPos);
        if (!(tile instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity second = (TransportNodeBlockEntity) tile;
        transfer(world, first, second);
        transfer(world, second, first);
    }

    private static void transfer(ServerWorld world, TransportNodeBlockEntity source,
                                 TransportNodeBlockEntity sink) {
        List<Container> sources = containers(world, source.energyStates(), true);
        List<Container> sinks = containers(world, sink.energyStates(), false);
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

    private static List<Container> containers(ServerWorld world, Map<BlockPos, NodeState> states,
                                               boolean source) {
        List<Container> result = new ArrayList<>();
        for (Map.Entry<BlockPos, NodeState> entry : states.entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match || !world.isLoaded(entry.getKey())) {
                continue;
            }
            TileEntity tile = world.getBlockEntity(entry.getKey());
            if (tile == null) {
                continue;
            }
            IEnergyStorage handler = tile.getCapability(CapabilityEnergy.ENERGY, null).orElse(null);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static final class Container {
        private final BlockPos pos;
        private final IEnergyStorage handler;

        private Container(BlockPos pos, IEnergyStorage handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
