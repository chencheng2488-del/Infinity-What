package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.energy.IEnergyStorage;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block FE transfer for a linked pair (1.12/1.12.1 port, Forge Energy). */
public final class TransportEnergyTransfer {

    private TransportEnergyTransfer() {
    }

    public static void tick(WorldServer level, TransportNodeTileEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isBlockLoaded(secondPos)) {
            return;
        }
        TileEntity secondEntity = level.getTileEntity(secondPos);
        if (!(secondEntity instanceof TransportNodeTileEntity)) {
            return;
        }
        TransportNodeTileEntity second = (TransportNodeTileEntity) secondEntity;
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        if (!first.energyEnabled() || !second.energyEnabled()) {
            return;
        }
        transfer(level, first, second);
        transfer(level, second, first);
    }

    private static void transfer(WorldServer level, TransportNodeTileEntity source,
                                 TransportNodeTileEntity sink) {
        List<Container> sources = containers(level, source.energyStates(), true);
        List<Container> sinks = containers(level, sink.energyStates(), false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }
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
                int sinksLeft = sinks.size() - k;
                int share = Math.max(1, remaining / Math.max(1, sinksLeft));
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

    private static List<Container> containers(WorldServer level, Map<BlockPos, NodeState> states,
                                               boolean source) {
        List<Container> result = new ArrayList<Container>();
        for (Map.Entry<BlockPos, NodeState> entry : states.entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match || !level.isBlockLoaded(entry.getKey())) {
                continue;
            }
            TileEntity tileEntity = level.getTileEntity(entry.getKey());
            if (tileEntity == null) {
                continue;
            }
            IEnergyStorage handler = findHandler(tileEntity, source);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static IEnergyStorage findHandler(TileEntity tileEntity, boolean source) {
        // Some blocks expose canExtract/canReceive on the null-side facade but the facade
        // accepts/returns 0. Test an actual unit before accepting a handler.
        for (EnumFacing side : EnumFacing.values()) {
            IEnergyStorage sided = tileEntity.getCapability(CapabilityEnergy.ENERGY, side);
            if (works(sided, source)) {
                return sided;
            }
        }
        IEnergyStorage direct = tileEntity.getCapability(CapabilityEnergy.ENERGY, null);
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

    private static final class Container {
        private final BlockPos pos;
        private final IEnergyStorage handler;

        private Container(BlockPos pos, IEnergyStorage handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
