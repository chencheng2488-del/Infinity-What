package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import com.bandybus.infwhat.transport.BlockPosLite;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.FluidTankInfo;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block fluid transfer for a linked pair.
 *
 * <p>Forge 1.9.4 has no fluid-handler capability: mods expose {@link IFluidHandler} directly on
 * the tile entity. The side argument is passed as {@code null} (unknown side).</p>
 */
public final class TransportFluidTransfer {

    private TransportFluidTransfer() {
    }

    public static void tick(WorldServer level, TransportNodeTileEntity first) {
        BlockPosLite secondPos = first.linkPos();
        if (secondPos == null || !level.blockExists(secondPos.getX(), secondPos.getY(), secondPos.getZ())) {
            return;
        }
        TileEntity secondEntity = level.getBlockTileEntity(secondPos.getX(), secondPos.getY(), secondPos.getZ());
        if (!(secondEntity instanceof TransportNodeTileEntity)) {
            return;
        }
        TransportNodeTileEntity second = (TransportNodeTileEntity) secondEntity;
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        if (!first.fluidEnabled() || !second.fluidEnabled()) {
            return;
        }
        transfer(level, first, second);
        transfer(level, second, first);
    }

    private static void transfer(WorldServer level, TransportNodeTileEntity source,
                                 TransportNodeTileEntity sink) {
        List<Container> sources = containers(level, source.fluidStates(), true);
        List<Container> sinks = containers(level, sink.fluidStates(), false);
        if (sources.isEmpty() || sinks.isEmpty()) {
            return;
        }
        for (Container from : sources) {
            FluidTankInfo[] tanks = from.handler.getTankInfo(null);
            if (tanks == null) {
                continue;
            }
            for (int tank = 0; tank < tanks.length; tank++) {
                FluidStack contents = tanks[tank].fluid;
                if (contents == null || contents.amount <= 0) {
                    continue;
                }
                FluidStack available = contents.copy();
                available.amount = Math.min(Math.max(1, source.fluidRate()), available.amount);
                FluidStack simulated = from.handler.drain(null, available, false);
                if (simulated == null || simulated.amount <= 0) {
                    continue;
                }
                int remaining = simulated.amount;
                int start = source.transferCursor() % Math.max(1, sinks.size());
                for (int k = 0; k < sinks.size() && remaining > 0; k++) {
                    Container to = sinks.get((start + k) % sinks.size());
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int sinksLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, sinksLeft));
                    FluidStack request = simulated.copy();
                    request.amount = Math.min(share, remaining);
                    int accepted = to.handler.fill(null, request, false);
                    if (accepted <= 0) {
                        continue;
                    }
                    FluidStack drainRequest = simulated.copy();
                    drainRequest.amount = accepted;
                    FluidStack drained = from.handler.drain(null, drainRequest, true);
                    if (drained == null || drained.amount <= 0) {
                        continue;
                    }
                    int filled = to.handler.fill(null, drained, true);
                    if (filled < drained.amount) {
                        FluidStack left = drained.copy();
                        left.amount = drained.amount - filled;
                        from.handler.fill(null, left, true);
                    }
                    remaining -= filled;
                    source.advanceTransferCursor();
                }
            }
        }
    }

    private static List<Container> containers(WorldServer level, Map<BlockPosLite, NodeState> states,
                                               boolean source) {
        List<Container> result = new ArrayList<Container>();
        for (Map.Entry<BlockPosLite, NodeState> entry : states.entrySet()) {
            NodeState state = entry.getValue();
            boolean match = source
                    ? state == NodeState.INPUT || state == NodeState.MIXED
                    : state == NodeState.OUTPUT || state == NodeState.MIXED;
            if (!match || !level.blockExists(entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ())) {
                continue;
            }
            TileEntity tileEntity = level.getBlockTileEntity(entry.getKey().getX(), entry.getKey().getY(), entry.getKey().getZ());
            if (tileEntity == null) {
                continue;
            }
            IFluidHandler handler = findHandler(tileEntity);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static IFluidHandler findHandler(TileEntity tileEntity) {
        return tileEntity instanceof IFluidHandler ? (IFluidHandler) tileEntity : null;
    }

    private static final class Container {
        private final BlockPosLite pos;
        private final IFluidHandler handler;

        private Container(BlockPosLite pos, IFluidHandler handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
