package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import com.bandybus.infwhat.transport.LegacyFluidHandlerAdapter;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.EnumHand;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.energy.CapabilityEnergy;
import net.minecraftforge.fluids.capability.CapabilityFluidHandler;
import net.minecraftforge.items.CapabilityItemHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Node Connector (1.12.2 port of the 2.3.5 NodeConnectorItem).
 *
 * <p>Shift+right-click: select first node, or unlink an already linked node.<br>
 * Right-click with a selection: pair with the second node.<br>
 * Right-click without selection: reverse every block state on a linked node.</p>
 */
public class NodeConnectorItem extends Item {

    private static final Map<UUID, BlockPos> SELECTIONS = new HashMap<UUID, BlockPos>();

    public NodeConnectorItem() {
        this.setRegistryName(InfinityWhat.MODID, "node_connector");
        this.setUnlocalizedName(InfinityWhat.MODID + ".node_connector");
        this.setMaxStackSize(1);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
    }

    private static void message(EntityPlayerMP player, String key, Object... args) {
        player.sendStatusMessage(new TextComponentTranslation(key, args));
    }

    @Override
    public ActionResult<ItemStack> onItemRightClick(ItemStack stack, World worldIn,
                                                    EntityPlayer playerIn, EnumHand handIn) {
        if (!worldIn.isRemote && playerIn instanceof EntityPlayerMP) {
            boolean had = SELECTIONS.remove(playerIn.getUniqueID()) != null;
            message((EntityPlayerMP) playerIn, had
                    ? "message.infwhat.transport.selection_cancelled"
                    : "message.infwhat.transport.no_node_selected");
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }

    @Override
    public EnumActionResult onItemUseFirst(ItemStack stack, EntityPlayer player, World world,
                                           BlockPos pos, EnumFacing side, float hitX, float hitY,
                                           float hitZ, EnumHand hand) {
        if (player == null) {
            return EnumActionResult.PASS;
        }
        TileEntity clickedBe = world.getTileEntity(pos);
        if (clickedBe instanceof TransportNodeTileEntity) {
            return EnumActionResult.PASS;
        }
        if (clickedBe == null || !isSupported(clickedBe)) {
            return EnumActionResult.PASS;
        }
        // A connector click on a supported block is a link action, not "open this block".
        if (world.isRemote) {
            return EnumActionResult.SUCCESS;
        }
        if (!(player instanceof EntityPlayerMP) || !(world instanceof WorldServer)) {
            return EnumActionResult.PASS;
        }
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
        if (SELECTIONS.get(serverPlayer.getUniqueID()) == null) {
            message(serverPlayer, "message.infwhat.transport.select_node_first");
            return EnumActionResult.SUCCESS;
        }
        return useOnBlock(serverPlayer, (WorldServer) world, pos);
    }

    private static boolean isSupported(TileEntity be) {
        return has(be, CapabilityItemHandler.ITEM_HANDLER_CAPABILITY)
                || has(be, CapabilityFluidHandler.FLUID_HANDLER_CAPABILITY)
                || LegacyFluidHandlerAdapter.wrap(be, null) != null
                || has(be, CapabilityEnergy.ENERGY);
    }

    private static <T> boolean has(TileEntity be, Capability<T> capability) {
        if (be.getCapability(capability, null) != null) {
            return true;
        }
        for (EnumFacing side : EnumFacing.values()) {
            if (be.getCapability(capability, side) != null) {
                return true;
            }
        }
        return false;
    }

    @Override
    public EnumActionResult onItemUse(ItemStack stack, EntityPlayer player, World worldIn,
                                      BlockPos pos, EnumHand hand, EnumFacing facing,
                                      float hitX, float hitY, float hitZ) {
        if (!(worldIn instanceof WorldServer) || !(player instanceof EntityPlayerMP)) {
            return EnumActionResult.SUCCESS;
        }
        WorldServer serverLevel = (WorldServer) worldIn;
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;

        TileEntity clickedBe = worldIn.getTileEntity(pos);
        if (!(clickedBe instanceof TransportNodeTileEntity)) {
            if (clickedBe != null && isSupported(clickedBe)) {
                // onItemUseFirst already handled this block click; do not process it twice.
                return EnumActionResult.SUCCESS;
            }
            return EnumActionResult.PASS;
        }
        TransportNodeTileEntity node = (TransportNodeTileEntity) clickedBe;

        UUID playerId = serverPlayer.getUniqueID();
        if (serverPlayer.isSneaking()) {
            BlockPos selected = SELECTIONS.get(playerId);
            if (pos.equals(selected)) {
                SELECTIONS.remove(playerId);
                message(serverPlayer, "message.infwhat.transport.node_deselected");
                return EnumActionResult.SUCCESS;
            }
            SELECTIONS.put(playerId, pos.toImmutable());
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            message(serverPlayer, node.isLinked()
                    ? "message.infwhat.transport.node_selected_linked"
                    : "message.infwhat.transport.node_selected_unlinked");
            return EnumActionResult.SUCCESS;
        }

        BlockPos first = SELECTIONS.get(playerId);
        if (first == null) {
            if (!node.isLinked()) {
                message(serverPlayer, "message.infwhat.transport.node_not_linked");
                return EnumActionResult.FAIL;
            }
            if (!canModify(serverPlayer, node)) {
                denied(serverPlayer);
                return EnumActionResult.FAIL;
            }
            node.reverseAll();
            TransportNodeWarnings.afterMutation(serverPlayer, node);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            message(serverPlayer, "message.infwhat.transport.node_states_reversed");
            return EnumActionResult.SUCCESS;
        }

        SELECTIONS.remove(playerId);
        if (first.equals(pos)) {
            message(serverPlayer, "message.infwhat.transport.cannot_link_self");
            return EnumActionResult.FAIL;
        }
        TileEntity firstEntity = serverLevel.getTileEntity(first);
        if (!(firstEntity instanceof TransportNodeTileEntity)) {
            message(serverPlayer, "message.infwhat.transport.first_node_gone");
            return EnumActionResult.FAIL;
        }
        TransportNodeTileEntity firstNode = (TransportNodeTileEntity) firstEntity;
        if (!canModify(serverPlayer, firstNode) || !canModify(serverPlayer, node)) {
            denied(serverPlayer);
            return EnumActionResult.FAIL;
        }
        boolean alreadyPaired = firstNode.isLinked() && firstNode.linkPos() != null
                && firstNode.linkPos().equals(pos)
                && node.isLinked() && node.linkPos() != null && node.linkPos().equals(first);
        if (alreadyPaired) {
            firstNode.unlink();
            ModNetworking.sendTransportSnapshot(serverPlayer, firstNode);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            message(serverPlayer, "message.infwhat.transport.nodes_unlinked");
            return EnumActionResult.SUCCESS;
        }
        if (!firstNode.linkTo(serverLevel, pos)) {
            message(serverPlayer, "message.infwhat.transport.link_failed");
            return EnumActionResult.FAIL;
        }

        firstNode.scanContainers(serverLevel);
        node.scanContainers(serverLevel);
        firstNode.autoAssignIfBlocked(node);
        TransportNodeWarnings.afterMutation(serverPlayer, firstNode);
        TransportNodeWarnings.afterMutation(serverPlayer, node);
        ModNetworking.sendTransportSnapshot(serverPlayer, firstNode);
        ModNetworking.sendTransportSnapshot(serverPlayer, node);
        message(serverPlayer, "message.infwhat.transport.nodes_linked");
        return EnumActionResult.SUCCESS;
    }

    private EnumActionResult useOnBlock(EntityPlayerMP player, WorldServer level,
                                        BlockPos clicked) {
        BlockPos selected = SELECTIONS.get(player.getUniqueID());
        if (selected == null) {
            message(player, "message.infwhat.transport.select_node_first");
            return EnumActionResult.FAIL;
        }
        TileEntity selectedEntity = level.getTileEntity(selected);
        if (!(selectedEntity instanceof TransportNodeTileEntity)) {
            SELECTIONS.remove(player.getUniqueID());
            message(player, "message.infwhat.transport.selected_node_gone");
            return EnumActionResult.FAIL;
        }
        TransportNodeTileEntity node = (TransportNodeTileEntity) selectedEntity;
        if (!canModify(player, node)) {
            denied(player);
            return EnumActionResult.FAIL;
        }
        if (!node.isWithinRange(clicked)) {
            message(player, "message.infwhat.transport.block_outside_radius");
            return EnumActionResult.FAIL;
        }
        TileEntity clickedBe = level.getTileEntity(clicked);
        BlockPos controller = clickedBe == null
                ? null : TransportNodeTileEntity.multiblockController(clickedBe);
        if (player.isSneaking()) {
            BlockPos target = controller != null && node.isMultiblockConnected(level, controller)
                    ? controller : clicked;
            if (!node.isBlockConnected(target)) {
                message(player, "message.infwhat.transport.block_not_connected");
                return EnumActionResult.SUCCESS;
            }
            node.detachBlock(target);
            ModNetworking.sendTransportSnapshot(player, node);
            message(player, "message.infwhat.transport.block_disconnected");
            return EnumActionResult.SUCCESS;
        }
        if (node.isBlockConnected(clicked)) {
            ModNetworking.sendTransportSnapshot(player, node);
            message(player, "message.infwhat.transport.block_already_connected");
            return EnumActionResult.SUCCESS;
        }
        if (controller != null && node.isMultiblockConnected(level, controller)) {
            ModNetworking.sendTransportSnapshot(player, node);
            message(player, "message.infwhat.transport.multiblock_already_connected");
            return EnumActionResult.SUCCESS;
        }
        if (!node.attachBlock(level, clicked)) {
            message(player, "message.infwhat.transport.block_attach_failed");
            return EnumActionResult.FAIL;
        }
        ModNetworking.sendTransportSnapshot(player, node);
        message(player, "message.infwhat.transport.block_connected");
        return EnumActionResult.SUCCESS;
    }

    private static boolean canModify(EntityPlayer player, TransportNodeTileEntity node) {
        return node.owner() == null || node.owner().equals(player.getUniqueID())
                || player.canUseCommand(2, "");
    }

    private static void denied(EntityPlayerMP player) {
        message(player, "message.infwhat.transport.no_permission");
    }
}
