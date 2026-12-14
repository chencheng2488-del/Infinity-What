package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorTileEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorTileEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.container.InfFluidGeneratorContainer;
import com.bandybus.infwhat.container.InfItemGeneratorContainer;
import com.bandybus.infwhat.transport.BlockPosLite;
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import cpw.mods.fml.relauncher.Side;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.common.util.ForgeDirection;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Network channel for GUI edits. Rates may exceed a container button id range, so they travel as
 * dedicated packets; redstone mode and batch size have their own messages as well.
 */
public final class ModNetworking {

    private static final SimpleNetworkWrapper INSTANCE =
            NetworkRegistry.INSTANCE.newSimpleChannel(InfinityWhat.MODID);

    private ModNetworking() {
    }

    public static void register() {
        INSTANCE.registerMessage(SetOutputRateMessage.Handler.class,
                SetOutputRateMessage.class, 0, Side.SERVER);
        INSTANCE.registerMessage(OutputRateResultMessage.Handler.class,
                OutputRateResultMessage.class, 1, Side.CLIENT);
        INSTANCE.registerMessage(SetRedstoneMessage.Handler.class,
                SetRedstoneMessage.class, 2, Side.SERVER);
        INSTANCE.registerMessage(SetBatchMessage.Handler.class,
                SetBatchMessage.class, 3, Side.SERVER);
        INSTANCE.registerMessage(SetOrdoSettingsMessage.Handler.class,
                SetOrdoSettingsMessage.class, 4, Side.SERVER);
        INSTANCE.registerMessage(TransportNodeRequestMessage.Handler.class,
                TransportNodeRequestMessage.class, 5, Side.SERVER);
        INSTANCE.registerMessage(TransportNodeActionMessage.Handler.class,
                TransportNodeActionMessage.class, 6, Side.SERVER);
        INSTANCE.registerMessage(TransportNodeFilterMessage.Handler.class,
                TransportNodeFilterMessage.class, 7, Side.SERVER);
        INSTANCE.registerMessage(TransportNodeSnapshotMessage.Handler.class,
                TransportNodeSnapshotMessage.class, 8, Side.CLIENT);
        INSTANCE.registerMessage(LootStudioActionMessage.Handler.class,
                LootStudioActionMessage.class, 9, Side.SERVER);
        INSTANCE.registerMessage(LootStudioDataMessage.Handler.class,
                LootStudioDataMessage.class, 10, Side.CLIENT);
        INSTANCE.registerMessage(LootStudioSaveJsonMessage.Handler.class,
                LootStudioSaveJsonMessage.class, 11, Side.SERVER);
    }

    /** Sends one Loot Studio GUI action to the server. */
    public static void sendLootStudioAction(String action, String entity, String item, String name,
                                            int index, int weight, int min, int max) {
        INSTANCE.sendToServer(new LootStudioActionMessage(action, entity, item, name, index,
                weight, min, max));
    }

    /** Sends raw JSON from the Loot Studio editor to the server. */
    public static void sendLootStudioSaveJson(String entity, String json) {
        INSTANCE.sendToServer(new LootStudioSaveJsonMessage(entity, json));
    }

    /** Sends the effective table JSON to one player. Server side only. */
    static void sendLootStudioData(EntityPlayerMP player, String table, String json) {
        INSTANCE.sendTo(new LootStudioDataMessage(table, json), player);
    }

    public static void sendTransportFilter(BlockPosLite nodePos, List<String> filter) {
        INSTANCE.sendToServer(new TransportNodeFilterMessage(nodePos, filter));
    }

    public static void requestTransportSnapshot(BlockPosLite pos) {
        INSTANCE.sendToServer(new TransportNodeRequestMessage(pos));
    }

    public static void sendTransportAction(BlockPosLite nodePos, int action,
                                           BlockPosLite targetPos, int value) {
        INSTANCE.sendToServer(new TransportNodeActionMessage(nodePos, action, targetPos, value));
    }

    public static void sendTransportSnapshot(EntityPlayerMP player,
                                             TransportNodeTileEntity node) {
        List<TransportNodeSnapshotMessage.Entry> entries =
                new ArrayList<TransportNodeSnapshotMessage.Entry>();
        if (node.getWorld() != null) {
            for (Map.Entry<BlockPosLite, NodeState> stateEntry : node.states().entrySet()) {
                BlockPosLite pos = stateEntry.getKey();
                if (entries.size() >= 512
                        || !node.getWorld().blockExists(pos.getX(), pos.getY(), pos.getZ())) {
                    continue;
                }
                entries.add(new TransportNodeSnapshotMessage.Entry(pos,
                        (byte) stateEntry.getValue().ordinal(),
                        !node.isVisualHidden(pos),
                        node.getWorld().getBlock(pos.getX(), pos.getY(), pos.getZ())
                                .getLocalizedName()));
            }
        }
        boolean op = player.canCommandSenderUseCommand(2, "");
        boolean editable = node.owner() == null || node.owner().equals(player.getUniqueID()) || op;
        EntityPlayerMP ownerPlayer = node.owner() == null ? null : findPlayer(node.owner());
        boolean visualAllowed = editable
                || (ownerPlayer != null && player.getTeam() != null
                && player.getTeam() == ownerPlayer.getTeam());
        INSTANCE.sendTo(new TransportNodeSnapshotMessage(node.getPos(), node.isLinked(),
                editable, node.radius(), entries, node.itemFilter(), node.fluidEnabled(),
                node.energyEnabled(), node.fluidStates().size(), node.energyStates().size(),
                node.itemRate(), node.fluidRate(), node.energyRate(), node.visualEnabled(),
                visualAllowed, node.linkPos()), player);
    }

    private static EntityPlayerMP findPlayer(UUID id) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return null;
        }
        for (Object entry : server.getConfigurationManager().playerEntityList) {
            if (entry instanceof EntityPlayerMP && id.equals(((EntityPlayerMP) entry).getUniqueID())) {
                return (EntityPlayerMP) entry;
            }
        }
        return null;
    }

    public static void sendOutputRate(int windowId, boolean fluidGenerator, long amount) {
        sendOutputRate(windowId, fluidGenerator, -1, amount);
    }

    public static void sendOutputRate(int windowId, boolean fluidGenerator, int side, long amount) {
        INSTANCE.sendToServer(new SetOutputRateMessage(windowId, fluidGenerator, side, amount));
    }

    public static void sendRedstone(int windowId, boolean fluidGenerator, int mode,
                                    int pulseOnTicks, int pulseOffTicks) {
        INSTANCE.sendToServer(new SetRedstoneMessage(
                windowId, fluidGenerator, mode, pulseOnTicks, pulseOffTicks));
    }

    public static void sendBatch(int windowId, boolean fluidGenerator, int size) {
        INSTANCE.sendToServer(new SetBatchMessage(windowId, fluidGenerator, size));
    }

    /** Sends an Ordo Usurpatory Matrix settings edit from the client to the server. */
    public static void sendOrdoSettings(int x, int y, int z, float speedMultiplier,
                                        int stabilityMode, float stabilityValue) {
        INSTANCE.sendToServer(new SetOrdoSettingsMessage(x, y, z, speedMultiplier,
                stabilityMode, stabilityValue));
    }

    static SimpleNetworkWrapper channel() {
        return INSTANCE;
    }

    static RateRejectReason fluidRejectReason(InfFluidGeneratorTileEntity tile, int side, long amount) {
        if (amount < 0L || amount > InfFluidGeneratorTileEntity.MAX_OUTPUT_RATE_MB) {
            return RateRejectReason.INVALID;
        }
        if (amount > InfinityWhatConfig.maxFluidRatePerSideMb()) {
            return RateRejectReason.LIMIT_SIDE;
        }
        long newTotal;
        if (side < 0) {
            newTotal = amount * enabledFluidSideCount(tile);
        } else {
            ForgeDirection direction = ForgeDirection.VALID_DIRECTIONS[side];
            newTotal = tile.getTotalEffectiveRateMb();
            if (tile.isOutputSideEnabled(direction)) {
                newTotal = newTotal - tile.getEffectiveSideRateMb(direction) + amount;
            }
        }
        return newTotal > InfinityWhatConfig.maxFluidTotalRateMb()
                ? RateRejectReason.LIMIT_TOTAL : RateRejectReason.NONE;
    }

    static int enabledFluidSideCount(InfFluidGeneratorTileEntity tile) {
        int count = 0;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (tile.isOutputSideEnabled(direction)) {
                count++;
            }
        }
        return count;
    }

    static RateRejectReason itemRejectReason(InfItemGeneratorTileEntity tile, int side, long amount) {
        if (amount < 0L || amount > Integer.MAX_VALUE) {
            return RateRejectReason.INVALID;
        }
        if (amount > InfinityWhatConfig.maxItemRatePerSide()) {
            return RateRejectReason.LIMIT_SIDE;
        }
        long newTotal;
        if (side < 0) {
            newTotal = amount * enabledItemSideCount(tile);
        } else {
            ForgeDirection direction = ForgeDirection.VALID_DIRECTIONS[side];
            newTotal = tile.getTotalEffectiveRate();
            if (tile.isOutputSideEnabled(direction)) {
                newTotal = newTotal - tile.getEffectiveSideRate(direction) + amount;
            }
        }
        return newTotal > InfinityWhatConfig.maxItemTotalRate()
                ? RateRejectReason.LIMIT_TOTAL : RateRejectReason.NONE;
    }

    static int enabledItemSideCount(InfItemGeneratorTileEntity tile) {
        int count = 0;
        for (ForgeDirection direction : ForgeDirection.VALID_DIRECTIONS) {
            if (tile.isOutputSideEnabled(direction)) {
                count++;
            }
        }
        return count;
    }

    static boolean validMenu(EntityPlayerMP player, int windowId) {
        Container menu = player.openContainer;
        return menu != null && windowId == menu.windowId && menu.canInteractWith(player);
    }

    static void applyRedstone(Container menu, boolean fluidGenerator, int mode,
                              int pulseOnTicks, int pulseOffTicks) {
        if (mode < 0 || mode >= RedstoneMode.values().length) {
            return;
        }
        RedstoneMode redstoneMode = RedstoneMode.byId(mode);
        if (fluidGenerator && menu instanceof InfFluidGeneratorContainer) {
            InfFluidGeneratorTileEntity tile =
                    ((InfFluidGeneratorContainer) menu).getTileEntity();
            if (tile.setPulseTicks(pulseOnTicks, pulseOffTicks)) {
                tile.setRedstoneMode(redstoneMode);
            }
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorContainer) {
            InfItemGeneratorTileEntity tile =
                    ((InfItemGeneratorContainer) menu).getTileEntity();
            if (tile.setPulseTicks(pulseOnTicks, pulseOffTicks)) {
                tile.setRedstoneMode(redstoneMode);
            }
        }
    }

    static void applyBatch(Container menu, boolean fluidGenerator, int size) {
        if (fluidGenerator && menu instanceof InfFluidGeneratorContainer) {
            ((InfFluidGeneratorContainer) menu).getTileEntity().setBatchSize(size);
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorContainer) {
            ((InfItemGeneratorContainer) menu).getTileEntity().setBatchSize(size);
        }
    }
}
