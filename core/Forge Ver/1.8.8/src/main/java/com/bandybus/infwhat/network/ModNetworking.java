package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorTileEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorTileEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.container.InfFluidGeneratorContainer;
import com.bandybus.infwhat.container.InfItemGeneratorContainer;
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.inventory.Container;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.BlockPos;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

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

    public static void sendLootStudioAction(String action, String entity, String item, String name,
                                            int index, int weight, int min, int max) {
        INSTANCE.sendToServer(new LootStudioActionMessage(action, entity, item, name,
                index, weight, min, max));
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        java.util.List<String> chunks = LootStudioWire.split(json);
        for (int i = 0; i < chunks.size(); i++) {
            INSTANCE.sendToServer(new LootStudioSaveJsonMessage(entity, i, chunks.size(), chunks.get(i)));
        }
    }

    public static void sendLootStudioData(EntityPlayerMP player, String table, String json) {
        java.util.List<String> chunks = LootStudioWire.split(json);
        for (int i = 0; i < chunks.size(); i++) {
            INSTANCE.sendTo(new LootStudioDataMessage(table, i, chunks.size(), chunks.get(i)), player);
        }
    }

    public static void sendTransportFilter(BlockPos nodePos, List<String> filter) {
        INSTANCE.sendToServer(new TransportNodeFilterMessage(nodePos, filter));
    }

    public static void requestTransportSnapshot(BlockPos pos) {
        INSTANCE.sendToServer(new TransportNodeRequestMessage(pos));
    }

    public static void sendTransportAction(BlockPos nodePos, int action, BlockPos targetPos,
                                           int value) {
        INSTANCE.sendToServer(new TransportNodeActionMessage(nodePos, action, targetPos, value));
    }

    public static void sendTransportSnapshot(EntityPlayerMP player,
                                             TransportNodeTileEntity node) {
        List<TransportNodeSnapshotMessage.Entry> entries =
                new ArrayList<TransportNodeSnapshotMessage.Entry>();
        if (node.getWorld() != null) {
            for (Map.Entry<BlockPos, NodeState> stateEntry : node.states().entrySet()) {
                if (entries.size() >= 512
                        || !node.getWorld().isBlockLoaded(stateEntry.getKey())) {
                    continue;
                }
                entries.add(new TransportNodeSnapshotMessage.Entry(stateEntry.getKey(),
                        (byte) stateEntry.getValue().ordinal(),
                        !node.isVisualHidden(stateEntry.getKey()),
                        node.getWorld().getBlockState(stateEntry.getKey()).getBlock()
                                .getLocalizedName()));
            }
        }
        boolean op = player.canCommandSenderUseCommand(2, "");
        boolean editable = node.owner() == null || node.owner().equals(player.getUniqueID()) || op;
        boolean visualAllowed = editable
                || (node.owner() != null && net.minecraft.server.MinecraftServer.getServer() != null
                && net.minecraft.server.MinecraftServer.getServer().getConfigurationManager()
                .getPlayerByUUID(node.owner()) != null
                && player.getTeam() != null
                && player.getTeam() == net.minecraft.server.MinecraftServer.getServer()
                .getConfigurationManager().getPlayerByUUID(node.owner()).getTeam());
        INSTANCE.sendTo(new TransportNodeSnapshotMessage(node.getPos(), node.isLinked(),
                editable, node.radius(), entries, node.itemFilter(), node.fluidEnabled(),
                node.energyEnabled(), node.fluidStates().size(), node.energyStates().size(),
                node.itemRate(), node.fluidRate(), node.energyRate(), node.visualEnabled(),
                visualAllowed, node.linkPos()), player);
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

    /** Shared channel instance used by the message handlers to send their reply. */
    static SimpleNetworkWrapper channel() {
        return INSTANCE;
    }

    /** Rejection check shared by the rate handler; keeps the validation in one place. */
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
            EnumFacing direction = EnumFacing.values()[side];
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
        for (EnumFacing direction : EnumFacing.values()) {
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
            EnumFacing direction = EnumFacing.values()[side];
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
        for (EnumFacing direction : EnumFacing.values()) {
            if (tile.isOutputSideEnabled(direction)) {
                count++;
            }
        }
        return count;
    }

    /** Checks the window id and range before a packet is allowed to touch a menu. */
    static boolean validMenu(EntityPlayerMP player, int windowId) {
        Container menu = player.openContainer;
        return menu != null && windowId == menu.windowId && menu.canInteractWith(player);
    }

    /** Shared redstone application used by the redstone message handler. */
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

    /** Shared batch application used by the batch message handler. */
    static void applyBatch(Container menu, boolean fluidGenerator, int size) {
        if (fluidGenerator && menu instanceof InfFluidGeneratorContainer) {
            ((InfFluidGeneratorContainer) menu).getTileEntity().setBatchSize(size);
        } else if (!fluidGenerator && menu instanceof InfItemGeneratorContainer) {
            ((InfItemGeneratorContainer) menu).getTileEntity().setBatchSize(size);
        }
    }
}
