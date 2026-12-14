package com.bandybus.infwhat.item;

import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.ItemUseContext;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.ActionResultType;
import net.minecraft.util.Direction;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TranslationTextComponent;
import net.minecraft.world.World;
import net.minecraft.world.server.ServerWorld;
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
    public ActionResult<ItemStack> use(World level, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            boolean had = SELECTIONS.remove(player.getUUID()) != null;
            serverPlayer.displayClientMessage(new TranslationTextComponent(had
                    ? "message.infwhat.transport.selection_cancelled"
                    : "message.infwhat.transport.no_node_selected"), true);
        }
        return new ActionResult<>(level.isClientSide ? ActionResultType.SUCCESS : ActionResultType.CONSUME, stack);
    }

    @Override
    public ActionResultType onItemUseFirst(ItemStack stack, ItemUseContext context) {
        PlayerEntity player = context.getPlayer();
        World level = context.getLevel();
        BlockPos clicked = context.getClickedPos();
        if (player == null) {
            return ActionResultType.PASS;
        }
        TileEntity clickedBe = level.getBlockEntity(clicked);
        if (clickedBe instanceof TransportNodeBlockEntity) {
            return ActionResultType.PASS;
        }
        if (clickedBe == null || !isSupported(clickedBe)) {
            return ActionResultType.PASS;
        }
        // A connector click on a supported block is a link action, not "open this block".
        if (level.isClientSide) {
            return ActionResultType.SUCCESS;
        }
        if (!(player instanceof ServerPlayerEntity) || !(level instanceof ServerWorld)) {
            return ActionResultType.PASS;
        }
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
        if (SELECTIONS.get(serverPlayer.getUUID()) == null) {
            serverPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.select_node_first"), true);
            return ActionResultType.SUCCESS;
        }
        return useOnBlock(serverPlayer, (ServerWorld) level, clicked);
    }

    private static boolean isSupported(TileEntity be) {
        return has(be, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
                || has(be, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
                || has(be, CapabilityEnergy.ENERGY);
    }

    private static <T> boolean has(TileEntity be, Capability<T> capability) {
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
    public ActionResultType useOn(ItemUseContext context) {
        World level = context.getLevel();
        PlayerEntity player = context.getPlayer();
        if (!(level instanceof ServerWorld) || !(player instanceof ServerPlayerEntity)) {
            return ActionResultType.SUCCESS;
        }
        ServerWorld serverLevel = (ServerWorld) level;
        ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;

        BlockPos clicked = context.getClickedPos();
        TileEntity clickedBe = level.getBlockEntity(clicked);
        if (!(clickedBe instanceof TransportNodeBlockEntity)) {
            if (clickedBe != null && isSupported(clickedBe)) {
                // onItemUseFirst already handled this block click; do not process it twice.
                return ActionResultType.SUCCESS;
            }
            return ActionResultType.PASS;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) clickedBe;

        UUID playerId = serverPlayer.getUUID();
        if (serverPlayer.isShiftKeyDown()) {
            BlockPos selected = SELECTIONS.get(playerId);
            if (clicked.equals(selected)) {
                SELECTIONS.remove(playerId);
                serverPlayer.displayClientMessage(new TranslationTextComponent(
                        "message.infwhat.transport.node_deselected"), true);
                return ActionResultType.SUCCESS;
            }
            SELECTIONS.put(playerId, clicked.immutable());
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            serverPlayer.displayClientMessage(new TranslationTextComponent(node.isLinked()
                    ? "message.infwhat.transport.node_selected_linked"
                    : "message.infwhat.transport.node_selected_unlinked"), true);
            return ActionResultType.SUCCESS;
        }

        BlockPos first = SELECTIONS.get(playerId);
        if (first == null) {
            if (!node.isLinked()) {
                serverPlayer.displayClientMessage(new TranslationTextComponent(
                        "message.infwhat.transport.node_not_linked"), true);
                return ActionResultType.FAIL;
            }
            if (!canModify(serverPlayer, node)) {
                denied(serverPlayer);
                return ActionResultType.FAIL;
            }
            node.reverseAll();
            TransportNodeWarnings.afterMutation(serverPlayer, node);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            serverPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.node_states_reversed"), true);
            return ActionResultType.SUCCESS;
        }

        SELECTIONS.remove(playerId);
        if (first.equals(clicked)) {
            serverPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.cannot_link_self"), true);
            return ActionResultType.FAIL;
        }
        TileEntity firstEntity = serverLevel.getBlockEntity(first);
        if (!(firstEntity instanceof TransportNodeBlockEntity)) {
            serverPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.first_node_gone"), true);
            return ActionResultType.FAIL;
        }
        TransportNodeBlockEntity firstNode = (TransportNodeBlockEntity) firstEntity;
        if (!canModify(serverPlayer, firstNode) || !canModify(serverPlayer, node)) {
            denied(serverPlayer);
            return ActionResultType.FAIL;
        }
        boolean alreadyPaired = firstNode.isLinked() && clicked.equals(firstNode.linkPos())
                && node.isLinked() && first.equals(node.linkPos());
        if (alreadyPaired) {
            firstNode.unlink();
            ModNetworking.sendTransportSnapshot(serverPlayer, firstNode);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            serverPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.nodes_unlinked"), true);
            return ActionResultType.SUCCESS;
        }
        if (!firstNode.linkTo(serverLevel, clicked)) {
            serverPlayer.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.link_failed"), true);
            return ActionResultType.FAIL;
        }

        firstNode.scanContainers(serverLevel);
        node.scanContainers(serverLevel);
        firstNode.autoAssignIfBlocked(node);
        TransportNodeWarnings.afterMutation(serverPlayer, firstNode);
        TransportNodeWarnings.afterMutation(serverPlayer, node);
        ModNetworking.sendTransportSnapshot(serverPlayer, firstNode);
        ModNetworking.sendTransportSnapshot(serverPlayer, node);
        serverPlayer.displayClientMessage(new TranslationTextComponent(
                "message.infwhat.transport.nodes_linked"), true);
        return ActionResultType.SUCCESS;
    }

    private ActionResultType useOnBlock(ServerPlayerEntity player, ServerWorld level, BlockPos clicked) {
        BlockPos selected = SELECTIONS.get(player.getUUID());
        if (selected == null) {
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.select_node_first"), true);
            return ActionResultType.FAIL;
        }
        TileEntity selectedEntity = level.getBlockEntity(selected);
        if (!(selectedEntity instanceof TransportNodeBlockEntity)) {
            SELECTIONS.remove(player.getUUID());
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.selected_node_gone"), true);
            return ActionResultType.FAIL;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) selectedEntity;
        if (!canModify(player, node)) {
            denied(player);
            return ActionResultType.FAIL;
        }
        if (!node.isWithinRange(clicked)) {
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.block_outside_radius"), true);
            return ActionResultType.FAIL;
        }
        TileEntity clickedBe = level.getBlockEntity(clicked);
        BlockPos controller = clickedBe == null
                ? null : TransportNodeBlockEntity.multiblockController(clickedBe);
        if (player.isShiftKeyDown()) {
            BlockPos target = controller != null && node.isMultiblockConnected(level, controller)
                    ? controller : clicked;
            if (!node.isBlockConnected(target)) {
                player.displayClientMessage(new TranslationTextComponent(
                        "message.infwhat.transport.block_not_connected"), true);
                return ActionResultType.SUCCESS;
            }
            node.detachBlock(target);
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.block_disconnected"), true);
            return ActionResultType.SUCCESS;
        }
        if (node.isBlockConnected(clicked)) {
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.block_already_connected"), true);
            return ActionResultType.SUCCESS;
        }
        if (controller != null && node.isMultiblockConnected(level, controller)) {
            ModNetworking.sendTransportSnapshot(player, node);
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.multiblock_already_connected"), true);
            return ActionResultType.SUCCESS;
        }
        if (!node.attachBlock(level, clicked)) {
            player.displayClientMessage(new TranslationTextComponent(
                    "message.infwhat.transport.block_attach_failed"), true);
            return ActionResultType.FAIL;
        }
        ModNetworking.sendTransportSnapshot(player, node);
        player.displayClientMessage(new TranslationTextComponent(
                "message.infwhat.transport.block_connected"), true);
        return ActionResultType.SUCCESS;
    }

    private static boolean canModify(ServerPlayerEntity player, TransportNodeBlockEntity node) {
        return node.owner() == null || node.owner().equals(player.getUUID())
                || player.hasPermissions(2);
    }

    private static void denied(ServerPlayerEntity player) {
        player.displayClientMessage(new TranslationTextComponent(
                "message.infwhat.transport.no_permission"), true);
    }
}
