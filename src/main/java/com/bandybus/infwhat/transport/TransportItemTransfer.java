package com.bandybus.infwhat.transport;

import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.items.CapabilityItemHandler;
import net.minecraftforge.items.IItemHandler;
import net.minecraftforge.items.ItemHandlerHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Direct per-block item transfer for a linked pair (1.16.5). */
public final class TransportItemTransfer {

    private static final int MAX_PER_SLOT = 8;

    private TransportItemTransfer() {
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
        List<Container> sources = containers(world, source.states(), true);
        List<Container> sinks = containers(world, sink.states(), false);
        for (Container from : sources) {
            for (int slot = 0; slot < from.handler.getSlots(); slot++) {
                ItemStack available = from.handler.extractItem(slot, MAX_PER_SLOT, true);
                if (available.isEmpty()) {
                    continue;
                }
                if (!source.itemFilter().isEmpty()) {
                    String id = net.minecraftforge.registries.ForgeRegistries.ITEMS
                            .getKey(available.getItem()).toString();
                    if (!source.itemFilter().contains(id)) {
                        continue;
                    }
                }
                for (Container to : sinks) {
                    if (to.pos.equals(from.pos)) {
                        continue;
                    }
                    ItemStack remaining = ItemHandlerHelper.insertItemStacked(to.handler,
                            available.copy(), true);
                    int accepted = available.getCount() - remaining.getCount();
                    if (accepted <= 0) {
                        continue;
                    }
                    ItemStack extracted = from.handler.extractItem(slot, accepted, false);
                    if (extracted.isEmpty()) {
                        continue;
                    }
                    ItemStack left = ItemHandlerHelper.insertItemStacked(to.handler, extracted, false);
                    if (!left.isEmpty()) {
                        from.handler.insertItem(slot, left, false);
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
            IItemHandler handler = tile.getCapability(
                    CapabilityItemHandler.ITEM_HANDLER_CAPABILITY, null).orElse(null);
            if (handler != null) {
                result.add(new Container(entry.getKey(), handler));
            }
        }
        return result;
    }

    private static final class Container {
        private final BlockPos pos;
        private final IItemHandler handler;

        private Container(BlockPos pos, IItemHandler handler) {
            this.pos = pos;
            this.handler = handler;
        }
    }
}
