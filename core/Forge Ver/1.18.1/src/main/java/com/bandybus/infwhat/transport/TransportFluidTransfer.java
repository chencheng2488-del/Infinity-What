package com.bandybus.infwhat.transport;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;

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
                    int slotsLeft = sinks.size() - k;
                    int share = Math.max(1, remaining / Math.max(1, slotsLeft));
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
            IFluidHandler handler = findHandler(be);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static IFluidHandler findHandler(BlockEntity be) {
        IFluidHandler direct = be.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : Direction.values()) {
            IFluidHandler sided = be.getCapability(CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, side).orElse(null);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    private record Container(BlockPos pos, IFluidHandler handler) {
    }
}
