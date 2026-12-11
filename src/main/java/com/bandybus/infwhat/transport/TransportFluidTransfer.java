package com.bandybus.infwhat.transport;

import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.fluids.capability.IFluidHandler;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block fluid transfer for a linked pair (1.16.5). */
public final class TransportFluidTransfer {

    private static final int MAX_MB = 1000;

    private TransportFluidTransfer() {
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
        List<Container> sources = containers(world, source.fluidStates(), true);
        List<Container> sinks = containers(world, sink.fluidStates(), false);
        for (Container from : sources) {
            for (int tank = 0; tank < from.handler.getTanks(); tank++) {
                FluidStack available = from.handler.getFluidInTank(tank).copy();
                if (available.isEmpty()) {
                    continue;
                }
                int amount = Math.min(MAX_MB, available.getAmount());
                FluidStack simulated = from.handler.drain(amount, IFluidHandler.FluidAction.SIMULATE);
                if (simulated.isEmpty()) {
                    continue;
                }
                for (Container to : sinks) {
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    int accepted = to.handler.fill(simulated, IFluidHandler.FluidAction.SIMULATE);
                    if (accepted <= 0) {
                        continue;
                    }
                    FluidStack drained = from.handler.drain(accepted, IFluidHandler.FluidAction.EXECUTE);
                    if (drained.isEmpty()) {
                        continue;
                    }
                    int filled = to.handler.fill(drained, IFluidHandler.FluidAction.EXECUTE);
                    if (filled < drained.getAmount()) {
                        FluidStack left = drained.copy();
                        left.setAmount(drained.getAmount() - filled);
                        from.handler.fill(left, IFluidHandler.FluidAction.EXECUTE);
                    }
                    break;
                }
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
            IFluidHandler handler = tile.getCapability(
                    CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY, null).orElse(null);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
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
