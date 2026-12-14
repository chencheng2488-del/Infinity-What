package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.Direction;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block fluid transfer for a linked pair. */
public final class TransportFluidTransfer {

    private TransportFluidTransfer() {
    }

    public static void tick(ServerWorld level, TransportNodeBlockEntity first) {
        BlockPos secondPos = first.linkPos();
        if (secondPos == null || !level.isLoaded(secondPos)) {
            return;
        }
        TileEntity secondEntity = level.getBlockEntity(secondPos);
        if (!(secondEntity instanceof TransportNodeBlockEntity)) {
            return;
        }
        TransportNodeBlockEntity second = (TransportNodeBlockEntity) secondEntity;
        if (!first.isMutuallyLinked(second)) {
            return;
        }
        if (!first.fluidEnabled() || !second.fluidEnabled()) {
            return;
        }
        transfer(level, first, second);
        transfer(level, second, first);
    }

    private static void transfer(ServerWorld level, TransportNodeBlockEntity source,
                                 TransportNodeBlockEntity sink) {
        List<Container> sources = containers(level, source.fluidStates(), true);
        List<Container> sinks = containers(level, sink.fluidStates(), false);
        for (Container from : sources) {
            for (int tank = 0; tank < from.handler.getTanks(); tank++) {
                FluidStack available = from.handler.getFluidInTank(tank).copy();
                if (available.isEmpty()) {
                    continue;
                }
                available.setAmount(Math.min(Math.max(1, source.fluidRate()), available.getAmount()));
                FluidStack simulated = from.handler.drain(available, IFluidHandler.FluidAction.SIMULATE);
                if (simulated.isEmpty()) {
                    continue;
                }
                int remaining = simulated.getAmount();
                int start = source.transferCursor() % Math.max(1, sinks.size());
                for (int k = 0; k < sinks.size() && remaining > 0; k++) {
                    Container to = sinks.get((start + k) % sinks.size());
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int sinksLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, sinksLeft));
                    FluidStack request = simulated.copy();
                    request.setAmount(Math.min(share, remaining));
                    int accepted = to.handler.fill(request, IFluidHandler.FluidAction.SIMULATE);
                    if (accepted <= 0) {
                        continue;
                    }
                    FluidStack drainRequest = simulated.copy();
                    drainRequest.setAmount(accepted);
                    FluidStack drained = from.handler.drain(drainRequest, IFluidHandler.FluidAction.EXECUTE);
                    if (drained.isEmpty()) {
                        continue;
                    }
                    int filled = to.handler.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                    if (filled < drained.getAmount()) {
                        FluidStack left = drained.copy();
                        left.setAmount(drained.getAmount() - filled);
                        from.handler.fill(left, IFluidHandler.FluidAction.EXECUTE);
                    }
                    remaining -= filled;
                    source.advanceTransferCursor();
                }
            }
        }
    }

    private static List<Container> containers(ServerWorld level, Map<BlockPos, NodeState> states,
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
            TileEntity tileEntity = level.getBlockEntity(entry.getKey());
            if (tileEntity == null) {
                continue;
            }
            FluidHandlerSource handler = findHandler(tileEntity);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler.handler));
            }
        }
        return result;
    }

    private static FluidHandlerSource findHandler(TileEntity tileEntity) {
        IFluidHandler direct = tileEntity.getCapability(
                CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);
        if (direct != null) {
            return new FluidHandlerSource(direct);
        }
        for (Direction side : Direction.values()) {
            IFluidHandler sided = tileEntity.getCapability(
                    CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side).orElse(null);
            if (sided != null) {
                return new FluidHandlerSource(sided);
            }
        }
        return null;
    }

    private static final class FluidHandlerSource {
        private final IFluidHandler handler;

        private FluidHandlerSource(IFluidHandler handler) {
            this.handler = handler;
        }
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
