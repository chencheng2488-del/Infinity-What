package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.transport.NodeState;
import com.bandybus.infwhat.transport.TransportNodeTileEntity;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Network channel for the GUI output-rate, redstone and batch edits. Values may exceed the range
 * of a container button id, so they travel as dedicated packets.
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

    public static void sendOrdoSettings(net.minecraft.util.math.BlockPos pos,
                                        float speedMultiplier, int stabilityMode,
                                        float stabilityValue) {
        INSTANCE.sendToServer(new SetOrdoSettingsMessage(pos, speedMultiplier, stabilityMode,
                stabilityValue));
    }

    // ------------------------------------------------------------------
    // Transport Node
    // ------------------------------------------------------------------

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
        boolean op = player.canUseCommand(2, "");
        boolean editable = node.owner() == null || node.owner().equals(player.getUniqueID()) || op;
        boolean visualAllowed = editable
                || (node.owner() != null && player.getServer() != null
                && player.getServer().getPlayerList().getPlayerByUUID(node.owner()) != null
                && player.getTeam() != null
                && player.getTeam() == player.getServer().getPlayerList()
                .getPlayerByUUID(node.owner()).getTeam());
        INSTANCE.sendTo(new TransportNodeSnapshotMessage(node.getPos(), node.isLinked(),
                editable, node.radius(), entries, node.itemFilter(), node.fluidEnabled(),
                node.energyEnabled(), node.fluidStates().size(), node.energyStates().size(),
                node.itemRate(), node.fluidRate(), node.energyRate(), node.visualEnabled(),
                visualAllowed, node.linkPos()), player);
    }

    // ------------------------------------------------------------------
    // Loot Studio
    // ------------------------------------------------------------------

    private static final int LOOT_CHUNK_CHARS = 6000;

    public static void sendLootStudioAction(String action, String entity, String item, String name,
                                            int index, int weight, int min, int max) {
        INSTANCE.sendToServer(new LootStudioActionMessage(
                action, entity, item, name, index, weight, min, max));
    }

    /**
     * 1.12's CPacketCustomPayload (client -> server) is limited to 32767 bytes, so the editor's
     * JSON is sent as numbered chunks; the server reassembles them per player.
     */
    public static void sendLootStudioSaveJson(String entity, String json) {
        List<String> chunks = lootChunks(json);
        for (int i = 0; i < chunks.size(); i++) {
            INSTANCE.sendToServer(new LootStudioSaveJsonMessage(
                    entity, i, chunks.size(), chunks.get(i)));
        }
    }

    public static void sendLootStudioData(EntityPlayerMP player, String table, String json) {
        List<String> chunks = lootChunks(json);
        for (int i = 0; i < chunks.size(); i++) {
            INSTANCE.sendTo(new LootStudioDataMessage(table, i, chunks.size(), chunks.get(i)), player);
        }
    }

    /** Splits by characters without ever cutting a surrogate pair. */
    private static List<String> lootChunks(String text) {
        String value = text == null ? "" : text;
        List<String> chunks = new ArrayList<String>();
        int position = 0;
        while (position < value.length()) {
            int end = Math.min(value.length(), position + LOOT_CHUNK_CHARS);
            if (end < value.length() && Character.isHighSurrogate(value.charAt(end - 1))) {
                end--;
            }
            if (end <= position) {
                end = Math.min(value.length(), position + 1);
            }
            chunks.add(value.substring(position, end));
            position = end;
        }
        if (chunks.isEmpty()) {
            chunks.add("");
        }
        return chunks;
    }

    static SimpleNetworkWrapper channel() {
        return INSTANCE;
    }
}
