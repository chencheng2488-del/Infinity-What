package com.bandybus.infwhat.item;

import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TranslatableComponent;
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
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;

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
            serverPlayer.displayClientMessage(new TranslatableComponent(had
                    ? "message.infwhat.transport.selection_cancelled"
                    : "message.infwhat.transport.no_node_selected"), true);
        }
        return InteractionResultHolder.sidedSuccess(player.getItemInHand(hand), level.isClientSide);
    }

    @Override
    public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
        Player player = context.getPlayer();
        Level level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        if (player == null || level.getBlockEntity(clicked) instanceof TransportNodeBlockEntity) {
            return InteractionResult.PASS;
        }
        BlockEntity be = level.getBlockEntity(clicked);
        if (be == null || !isSupported(be)) {
            return InteractionResult.PASS;
        }
        // A connector click on a supported block is a link action, not "open this block".
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (!(player instanceof ServerPlayer serverPlayer) || !(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }
        if (SELECTIONS.get(serverPlayer.getUUID()) == null) {
            serverPlayer.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.select_node_first"), true);
            return InteractionResult.SUCCESS;
        }
        return useOnBlock(serverPlayer, serverLevel, clicked);
    }

    private static boolean isSupported(BlockEntity be) {
        return has(be, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
                || has(be, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
                || has(be, CapabilityEnergy.ENERGY);
    }

    private static <T> boolean has(BlockEntity be, Capability<T> capability) {
        if (be.getCapability(capability, null).isPresent()) {
            return true;
        }
        for (Direction side : Direction.values()) {
            if (be.getCapability(capability, side).isPresent()) {
                return true;
            }
        }
        return false;
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel level)
                || !(context.getPlayer() instanceof ServerPlayer player)) {
            return InteractionResult.SUCCESS;
        }

        BlockPos clicked = context.getClickedPos();
        if (!(level.getBlockEntity(clicked) instanceof TransportNodeBlockEntity node)) {
            BlockEntity be = level.getBlockEntity(clicked);
            if (be != null && isSupported(be)) {
                // onItemUseFirst already handled this block click; do not process it twice.
                return InteractionResult.SUCCESS;
            }
            return InteractionResult.PASS;
        }

        UUID playerId = player.getUUID();
        if (player.isShiftKeyDown()) {
            BlockPos selected = SELECTIONS.get(playerId);
            if (clicked.equals(selected)) {
                SELECTIONS.remove(playerId);
                player.displayClientMessage(new TranslatableComponent(
                        "message.infwhat.transport.node_deselected"), true);
                return InteractionResult.SUCCESS;
            }
            SELECTIONS.put(playerId, clicked.immutable());
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslatableComponent(node.isLinked()
                    ? "message.infwhat.transport.node_selected_linked"
                    : "message.infwhat.transport.node_selected_unlinked"), true);
            return InteractionResult.SUCCESS;
        }

        BlockPos first = SELECTIONS.get(playerId);
        if (first == null) {
            if (!node.isLinked()) {
                player.displayClientMessage(new TranslatableComponent(
                        "message.infwhat.transport.node_not_linked"), true);
                return InteractionResult.FAIL;
            }
            if (!canModify(player, node)) {
                denied(player);
                return InteractionResult.FAIL;
            }
            node.reverseAll();
            TransportNodeWarnings.afterMutation(player, node);
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.node_states_reversed"), true);
            return InteractionResult.SUCCESS;
        }

        SELECTIONS.remove(playerId);
        if (first.equals(clicked)) {
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.cannot_link_self"), true);
            return InteractionResult.FAIL;
        }
        if (!(level.getBlockEntity(first) instanceof TransportNodeBlockEntity firstNode)) {
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.first_node_gone"), true);
            return InteractionResult.FAIL;
        }
        if (!canModify(player, firstNode) || !canModify(player, node)) {
            denied(player);
            return InteractionResult.FAIL;
        }
        boolean alreadyPaired = firstNode.isLinked() && clicked.equals(firstNode.linkPos())
                && node.isLinked() && first.equals(node.linkPos());
        if (alreadyPaired) {
            firstNode.unlink();
            ModNetworking.sendTransportSnapshot(player, firstNode);
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.nodes_unlinked"), true);
            return InteractionResult.SUCCESS;
        }
        if (!firstNode.linkTo(level, clicked)) {
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.link_failed"), true);
            return InteractionResult.FAIL;
        }

        firstNode.scanContainers(level);
        node.scanContainers(level);
        firstNode.autoAssignIfBlocked(node);
        TransportNodeWarnings.afterMutation(player, firstNode);
        TransportNodeWarnings.afterMutation(player, node);
        ModNetworking.sendTransportSnapshot(player, firstNode);
        ModNetworking.sendTransportSnapshot(player, node);
        player.displayClientMessage(new TranslatableComponent(
                "message.infwhat.transport.nodes_linked"), true);
        return InteractionResult.SUCCESS;
    }

    private InteractionResult useOnBlock(ServerPlayer player, ServerLevel level, BlockPos clicked) {
        BlockPos selected = SELECTIONS.get(player.getUUID());
        if (selected == null) {
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.select_node_first"), true);
            return InteractionResult.FAIL;
        }
        if (!(level.getBlockEntity(selected) instanceof TransportNodeBlockEntity node)) {
            SELECTIONS.remove(player.getUUID());
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.selected_node_gone"), true);
            return InteractionResult.FAIL;
        }
        if (!canModify(player, node)) {
            denied(player);
            return InteractionResult.FAIL;
        }
        if (!node.isWithinRange(clicked)) {
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.block_outside_radius"), true);
            return InteractionResult.FAIL;
        }
        BlockEntity clickedBe = level.getBlockEntity(clicked);
        BlockPos controller = clickedBe == null
                ? null : TransportNodeBlockEntity.multiblockController(clickedBe);
        if (player.isShiftKeyDown()) {
            BlockPos target = controller != null && node.isMultiblockConnected(level, controller)
                    ? controller : clicked;
            if (!node.isBlockConnected(target)) {
                player.displayClientMessage(new TranslatableComponent(
                        "message.infwhat.transport.block_not_connected"), true);
                return InteractionResult.SUCCESS;
            }
            node.detachBlock(target);
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.block_disconnected"), true);
            return InteractionResult.SUCCESS;
        }
        if (node.isBlockConnected(clicked)) {
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.block_already_connected"), true);
            return InteractionResult.SUCCESS;
        }
        if (controller != null && node.isMultiblockConnected(level, controller)) {
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.multiblock_already_connected"), true);
            return InteractionResult.SUCCESS;
        }
        if (!node.attachBlock(level, clicked)) {
            player.displayClientMessage(new TranslatableComponent(
                    "message.infwhat.transport.block_attach_failed"), true);
            return InteractionResult.FAIL;
        }
        ModNetworking.sendTransportSnapshot(player, node);
        player.displayClientMessage(new TranslatableComponent(
                "message.infwhat.transport.block_connected"), true);
        return InteractionResult.SUCCESS;
    }

    private static boolean canModify(ServerPlayer player, TransportNodeBlockEntity node) {
        return node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2);
    }

    private static void denied(ServerPlayer player) {
        player.displayClientMessage(new TranslatableComponent(
                "message.infwhat.transport.no_permission"), true);
    }
}
