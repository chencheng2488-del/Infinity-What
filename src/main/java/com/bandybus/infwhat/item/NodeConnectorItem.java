package com.bandybus.infwhat.item;

import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** 1.16.5 node connector: sneak-use selects, use pairs, use on a linked node reverses. */
public class NodeConnectorItem extends Item {

    private static final Map<UUID, BlockPos> SELECTIONS = new HashMap<>();

    public NodeConnectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResultType useOn(ItemUseContext context) {
        ServerWorld world = context.getLevel() instanceof ServerWorld
                ? (ServerWorld) context.getLevel() : null;
        PlayerEntity player = context.getPlayer();
        if (world == null || player == null) {
            return ActionResultType.PASS;
        }
        BlockPos pos = context.getClickedPos();
        if (!(world.getBlockEntity(pos) instanceof TransportNodeBlockEntity)) {
            return ActionResultType.PASS;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) world.getBlockEntity(pos);
        UUID id = player.getUUID();
        if (player.isShiftKeyDown()) {
            if (node.isLinked()) {
                node.unlink();
                player.displayClientMessage(new StringTextComponent("[infwhat] node unlinked"), true);
            } else {
                SELECTIONS.put(id, pos);
                player.displayClientMessage(new StringTextComponent("[infwhat] node selected"), true);
            }
            return ActionResultType.CONSUME;
        }
        BlockPos selected = SELECTIONS.remove(id);
        if (selected == null) {
            if (node.isLinked()) {
                node.reverseAll();
                player.displayClientMessage(new StringTextComponent("[infwhat] node reversed"), true);
                return ActionResultType.CONSUME;
            }
            player.displayClientMessage(new StringTextComponent("[infwhat] sneak-use a node first"), true);
            return ActionResultType.CONSUME;
        }
        if (selected.equals(pos) || !(world.getBlockEntity(selected) instanceof TransportNodeBlockEntity)) {
            player.displayClientMessage(new StringTextComponent("[infwhat] invalid selection"), true);
            return ActionResultType.CONSUME;
        }
        TransportNodeBlockEntity first = (TransportNodeBlockEntity) world.getBlockEntity(selected);
        first.scanContainers(world);
        node.scanContainers(world);
        if (first.linkTo(world, pos)) {
            first.autoAssignIfBlocked(node);
            player.displayClientMessage(new StringTextComponent("[infwhat] nodes linked"), true);
        } else {
            player.displayClientMessage(new StringTextComponent("[infwhat] link failed"), true);
        }
        return ActionResultType.CONSUME;
    }
}
