package com.bandybus.infwhat.item;

import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Node Connector.
 *
 * <p>Shift+right-click: select first node, or unlink an already linked node.<br>
 * Right-click with a selection: pair with the second node.<br>
 * Right-click without selection: reverse every block state on a linked node.</p>
 */
public class NodeConnectorItem extends Item {

    private static final Map<UUID, BlockPos> SELECTIONS = new HashMap<>();

    public NodeConnectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        if (!level.isClientSide && player instanceof ServerPlayer serverPlayer) {
            boolean had = SELECTIONS.remove(player.getUUID()) != null;
            serverPlayer.displayClientMessage(Component.literal(had
                    ? "[infwhat] selection cancelled"
                    : "[infwhat] no node selected"), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)
                || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }

        BlockPos clicked = context.getClickedPos();
        if (!(level.getBlockEntity(clicked) instanceof TransportNodeBlockEntity node)) {
            player.displayClientMessage(Component.literal("[infwhat] not a transport node"), true);
            return InteractionResult.FAIL;
        }

        UUID playerId = player.getUUID();
        if (player.isShiftKeyDown()) {
            if (node.isLinked()) {
                if (!canModify(player, node)) {
                    denied(player);
                    return InteractionResult.FAIL;
                }
                node.unlink();
                SELECTIONS.remove(playerId);
                player.displayClientMessage(Component.literal("[infwhat] node unlinked"), true);
                return InteractionResult.SUCCESS;
            }
            SELECTIONS.put(playerId, clicked.immutable());
            player.displayClientMessage(Component.literal(
                    "[infwhat] selected first node; right-click the second node"), true);
            return InteractionResult.SUCCESS;
        }

        BlockPos first = SELECTIONS.get(playerId);
        if (first == null) {
            if (!node.isLinked()) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] node is not linked; shift-right-click to select"), true);
                return InteractionResult.FAIL;
            }
            if (!canModify(player, node)) {
                denied(player);
                return InteractionResult.FAIL;
            }
            node.reverseAll();
            TransportNodeWarnings.afterMutation(player, node);
            player.displayClientMessage(Component.literal("[infwhat] node states reversed"), true);
            return InteractionResult.SUCCESS;
        }

        SELECTIONS.remove(playerId);
        if (first.equals(clicked)) {
            player.displayClientMessage(Component.literal("[infwhat] cannot link a node to itself"), true);
            return InteractionResult.FAIL;
        }
        if (!(level.getBlockEntity(first) instanceof TransportNodeBlockEntity firstNode)) {
            player.displayClientMessage(Component.literal("[infwhat] first node is gone"), true);
            return InteractionResult.FAIL;
        }
        if (!canModify(player, firstNode) || !canModify(player, node)) {
            denied(player);
            return InteractionResult.FAIL;
        }
        if (!firstNode.linkTo(level, clicked)) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] link failed: one node is already linked"), true);
            return InteractionResult.FAIL;
        }

        firstNode.scanContainers(level);
        node.scanContainers(level);
        firstNode.autoAssignIfBlocked(node);
        TransportNodeWarnings.afterMutation(player, firstNode);
        TransportNodeWarnings.afterMutation(player, node);
        player.displayClientMessage(Component.literal("[infwhat] nodes linked"), true);
        return InteractionResult.SUCCESS;
    }

    private static boolean canModify(ServerPlayer player, TransportNodeBlockEntity node) {
        return node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2);
    }

    private static void denied(ServerPlayer player) {
        player.displayClientMessage(Component.literal("[infwhat] you cannot modify this node"), true);
    }
}
