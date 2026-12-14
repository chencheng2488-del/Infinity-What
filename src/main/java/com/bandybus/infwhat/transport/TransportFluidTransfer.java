package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;
import net.minecraftforge.fluids.capability.IFluidTankProperties;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Direct per-block fluid transfer for a linked pair (1.12/1.12.1 port).
 *
 * <p>1.12.2 uses {@code getTankProperties()} and {@code fill/drain(stack, boolean)} instead of
 * the 1.16.5 {@code FluidAction} API; null is the empty stack on this version.</p>
 */
public final class TransportFluidTransfer {

    private TransportFluidTransfer() {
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
            IFluidTankProperties[] tanks = from.handler.getTankProperties();
            if (tanks == null) {
                continue;
            }
            for (int tank = 0; tank < tanks.length; tank++) {
                FluidStack contents = tanks[tank].getContents();
                if (contents == null || contents.amount <= 0) {
                    continue;
                }
                FluidStack available = contents.copy();
                available.amount = Math.min(Math.max(1, source.fluidRate()), available.amount);
                FluidStack simulated = from.handler.drain(available, false);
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
                    int accepted = to.handler.fill(request, false);
                    if (accepted <= 0) {
                        continue;
                    }
                    FluidStack drainRequest = simulated.copy();
                    drainRequest.amount = accepted;
                    FluidStack drained = from.handler.drain(drainRequest, true);
                    if (drained == null || drained.amount <= 0) {
                        continue;
                    }
                    int filled = to.handler.fill(drained, true);
                    if (filled < drained.amount) {
                        FluidStack left = drained.copy();
                        left.amount = drained.amount - filled;
                        from.handler.fill(left, true);
                    }
                    remaining -= filled;
                    source.advanceTransferCursor();
                }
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
            IFluidHandler handler = findHandler(tileEntity);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static IFluidHandler findHandler(TileEntity tileEntity) {
        IFluidHandler direct = tileEntity.getCapability(
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null);
        if (direct != null) {
            return direct;
        }
        for (EnumFacing side : EnumFacing.values()) {
            IFluidHandler sided = tileEntity.getCapability(
                    CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private static final class Container {
        private final BlockPos pos;
        private final IFluidHandler handler;

        private Container(BlockPos pos, IFluidHandler handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
