package com.bandybus.infwhat.item;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.creative.ModCreativeTab;
import com.bandybus.infwhat.network.ModNetworking;
import com.bandybus.infwhat.transport.BlockPosLite;
import com.bandybus.infwhat.transport.PlayerIds;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import com.bandybus.infwhat.transport.TransportNodeWarnings;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.IInventory;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fluids.IFluidHandler;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Node Connector (1.7.10 port of the 2.3.5 NodeConnectorItem).
 *
 * <p>Shift+right-click: select first node, or unlink an already linked node.<br>
 * Right-click with a selection: pair with the second node.<br>
 * Right-click without selection: reverse every block state on a linked node.</p>
 */
public class NodeConnectorItem extends Item {

    private static final Map<UUID, BlockPosLite> SELECTIONS = new HashMap<UUID, BlockPosLite>();

    public NodeConnectorItem(int itemId) {
        super(itemId);
        this.setUnlocalizedName(InfinityWhat.MODID + ".node_connector");
        this.setTextureName(InfinityWhat.MODID + ":node_connector");
        this.setMaxStackSize(1);
        this.setCreativeTab(ModCreativeTab.INSTANCE);
    }

    private static void message(EntityPlayer player, String key, Object... args) {
        player.addChatMessage(EnumChatFormatting.RED + StatCollector.translateToLocalFormatted(key, args));
    }

    @Override
    public ItemStack onItemRightClick(ItemStack stack, World worldIn, EntityPlayer playerIn) {
        if (!worldIn.isRemote && playerIn instanceof EntityPlayerMP) {
            boolean had = SELECTIONS.remove(PlayerIds.of(playerIn)) != null;
            message(playerIn, had
                    ? "message.infwhat.transport.selection_cancelled"
                    : "message.infwhat.transport.no_node_selected");
        }
        return stack;
    }

    public boolean onItemUseFirst(ItemStack stack, EntityPlayer player, World world,
                                  int x, int y, int z, int side, float hitX, float hitY,
                                  float hitZ) {
        if (player == null) {
            return false;
        }
        TileEntity clickedBe = world.getBlockTileEntity(x, y, z);
        if (clickedBe instanceof TransportNodeTileEntity) {
            return false;
        }
        if (clickedBe == null || !isSupported(clickedBe)) {
            return false;
        }
        // A connector click on a supported block is a link action, not "open this block".
        if (world.isRemote) {
            return true;
        }
        if (!(player instanceof EntityPlayerMP) || !(world instanceof WorldServer)) {
            return false;
        }
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
        if (SELECTIONS.get(PlayerIds.of(serverPlayer)) == null) {
            message(serverPlayer, "message.infwhat.transport.select_node_first");
            return true;
        }
        return useOnBlock(serverPlayer, world, new BlockPosLite(x, y, z));
    }

    private static boolean isSupported(TileEntity be) {
        return be instanceof IInventory || be instanceof IFluidHandler;
    }

    @Override
    public boolean onItemUse(ItemStack stack, EntityPlayer player, World worldIn,
                             int x, int y, int z, int side, float hitX, float hitY, float hitZ) {
        if (!(worldIn instanceof WorldServer) || !(player instanceof EntityPlayerMP)) {
            return true;
        }
        EntityPlayerMP serverPlayer = (EntityPlayerMP) player;
        BlockPosLite pos = new BlockPosLite(x, y, z);

        TileEntity clickedBe = worldIn.getBlockTileEntity(x, y, z);
        if (!(clickedBe instanceof TransportNodeTileEntity)) {
            if (clickedBe != null && isSupported(clickedBe)) {
                // onItemUseFirst already handled this block click; do not process it twice.
                return true;
            }
            return false;
        }
        TransportNodeTileEntity node = (TransportNodeTileEntity) clickedBe;
        WorldServer serverLevel = (WorldServer) worldIn;

        UUID playerId = PlayerIds.of(serverPlayer);
        if (serverPlayer.isSneaking()) {
            BlockPosLite selected = SELECTIONS.get(playerId);
            if (pos.equals(selected)) {
                SELECTIONS.remove(playerId);
                message(serverPlayer, "message.infwhat.transport.node_deselected");
                return true;
            }
            SELECTIONS.put(playerId, pos);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            message(serverPlayer, node.isLinked()
                    ? "message.infwhat.transport.node_selected_linked"
                    : "message.infwhat.transport.node_selected_unlinked");
            return true;
        }

        BlockPosLite first = SELECTIONS.get(playerId);
        if (first == null) {
            if (!node.isLinked()) {
                message(serverPlayer, "message.infwhat.transport.node_not_linked");
                return false;
            }
            if (!canModify(serverPlayer, node)) {
                denied(serverPlayer);
                return false;
            }
            node.reverseAll();
            TransportNodeWarnings.afterMutation(serverPlayer, node);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            message(serverPlayer, "message.infwhat.transport.node_states_reversed");
            return true;
        }

        SELECTIONS.remove(playerId);
        if (first.equals(pos)) {
            message(serverPlayer, "message.infwhat.transport.cannot_link_self");
            return false;
        }
        TileEntity firstEntity = serverLevel.getBlockTileEntity(first.getX(), first.getY(), first.getZ());
        if (!(firstEntity instanceof TransportNodeTileEntity)) {
            message(serverPlayer, "message.infwhat.transport.first_node_gone");
            return false;
        }
        TransportNodeTileEntity firstNode = (TransportNodeTileEntity) firstEntity;
        if (!canModify(serverPlayer, firstNode) || !canModify(serverPlayer, node)) {
            denied(serverPlayer);
            return false;
        }
        boolean alreadyPaired = firstNode.isLinked() && firstNode.linkPos() != null
                && firstNode.linkPos().equals(pos)
                && node.isLinked() && node.linkPos() != null && node.linkPos().equals(first);
        if (alreadyPaired) {
            firstNode.unlink();
            ModNetworking.sendTransportSnapshot(serverPlayer, firstNode);
            ModNetworking.sendTransportSnapshot(serverPlayer, node);
            message(serverPlayer, "message.infwhat.transport.nodes_unlinked");
            return true;
        }
        if (!firstNode.linkTo(serverLevel, pos)) {
            message(serverPlayer, "message.infwhat.transport.link_failed");
            return false;
        }

        firstNode.scanContainers(serverLevel);
        node.scanContainers(serverLevel);
        firstNode.autoAssignIfBlocked(node);
        TransportNodeWarnings.afterMutation(serverPlayer, firstNode);
        TransportNodeWarnings.afterMutation(serverPlayer, node);
        // The second node is the newly clicked one; show the originally selected
        // node last so the client's range/connection overlay is anchored at the
        // node the player selected, not at its partner.
        ModNetworking.sendTransportSnapshot(serverPlayer, node);
        ModNetworking.sendTransportSnapshot(serverPlayer, firstNode);
        message(serverPlayer, "message.infwhat.transport.nodes_linked");
        return true;
    }

    private boolean useOnBlock(EntityPlayerMP player, World level, BlockPosLite clicked) {
        BlockPosLite selected = SELECTIONS.get(PlayerIds.of(player));
        if (selected == null) {
            message(player, "message.infwhat.transport.select_node_first");
            return false;
        }
        TileEntity selectedEntity = level.getBlockTileEntity(selected.getX(), selected.getY(),
                selected.getZ());
        if (!(selectedEntity instanceof TransportNodeTileEntity)) {
            SELECTIONS.remove(PlayerIds.of(player));
            message(player, "message.infwhat.transport.selected_node_gone");
            return false;
        }
        TransportNodeTileEntity node = (TransportNodeTileEntity) selectedEntity;
        if (!canModify(player, node)) {
            denied(player);
            return false;
        }
        if (!node.isWithinRange(clicked)) {
            message(player, "message.infwhat.transport.block_outside_radius");
            return false;
        }
        TileEntity clickedBe = level.getBlockTileEntity(clicked.getX(), clicked.getY(), clicked.getZ());
        BlockPosLite controller = clickedBe == null
                ? null : TransportNodeTileEntity.multiblockController(clickedBe);
        if (player.isSneaking()) {
            BlockPosLite target = controller != null
                    && node.isMultiblockConnected((WorldServer) level, controller)
                    ? controller : clicked;
            if (!node.isBlockConnected(target)) {
                message(player, "message.infwhat.transport.block_not_connected");
                return true;
            }
            node.detachBlock(target);
            ModNetworking.sendTransportSnapshot(player, node);
            message(player, "message.infwhat.transport.block_disconnected");
            return true;
        }
        if (node.isBlockConnected(clicked)) {
            ModNetworking.sendTransportSnapshot(player, node);
            message(player, "message.infwhat.transport.block_already_connected");
            return true;
        }
        if (controller != null && node.isMultiblockConnected((WorldServer) level, controller)) {
            ModNetworking.sendTransportSnapshot(player, node);
            message(player, "message.infwhat.transport.multiblock_already_connected");
            return true;
        }
        if (!node.attachBlock((WorldServer) level, clicked)) {
            message(player, "message.infwhat.transport.block_attach_failed");
            return false;
        }
        ModNetworking.sendTransportSnapshot(player, node);
        message(player, "message.infwhat.transport.block_connected");
        return true;
    }

    private static boolean canModify(EntityPlayer player, TransportNodeTileEntity node) {
        return node.owner() == null || node.owner().equals(PlayerIds.of(player))
                || player.canCommandSenderUseCommand(2, "");
    }

    private static void denied(EntityPlayer player) {
        message(player, "message.infwhat.transport.no_permission");
    }
}
