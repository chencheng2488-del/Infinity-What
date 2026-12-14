package com.bandybus.infwhat.network;

import cpw.mods.fml.common.network.IPacketHandler;
import cpw.mods.fml.common.network.NetworkRegistry;
import cpw.mods.fml.common.network.PacketDispatcher;
import cpw.mods.fml.common.network.Player;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.network.INetworkManager;
import net.minecraft.network.packet.Packet250CustomPayload;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;

/**
 * Loot Studio network channel for 1.6.4.
 *
 * <p>1.6.4 has no SimpleNetworkWrapper, so this uses a dedicated {@code infwhatloot} channel with
 * a one byte opcode and a {@link DataOutputStream} payload. Server-bound messages are validated in
 * {@link LootStudioServerActions}; server-bound data is parked in {@code LootStudioClient} on the
 * client (via reflection so the dedicated server never loads client classes).</p>
 */
public final class LootStudioNetworking implements IPacketHandler {

    public static final String CHANNEL = "infwhatloot";

    private static final byte OP_ACTION = 1;
    private static final byte OP_DATA = 2;
    private static final byte OP_SAVE_JSON = 3;

    private static final LootStudioNetworking INSTANCE = new LootStudioNetworking();

    private LootStudioNetworking() {
    }

    public static void register() {
        NetworkRegistry.instance().registerChannel(INSTANCE, CHANNEL);
    }

    public static void sendLootStudioAction(String action, String entity, String item, String name,
                                  int index, int weight, int min, int max) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(OP_ACTION);
            writeString(out, action);
            writeString(out, entity);
            writeString(out, item);
            writeString(out, name);
            out.writeInt(index);
            out.writeInt(weight);
            out.writeInt(min);
            out.writeInt(max);
            sendToServer(bytes.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("cannot encode a Loot Studio action", exception);
        }
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(OP_SAVE_JSON);
            writeString(out, entity);
            writeString(out, json);
            sendToServer(bytes.toByteArray());
        } catch (IOException exception) {
            throw new IllegalStateException("cannot encode a Loot Studio JSON save", exception);
        }
    }

    /** Server -> one player: the effective table JSON. */
    public static void sendData(EntityPlayerMP player, String table, String json) {
        try {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            DataOutputStream out = new DataOutputStream(bytes);
            out.writeByte(OP_DATA);
            writeString(out, table);
            writeString(out, json);
            player.playerNetServerHandler.sendPacketToPlayer(
                    PacketDispatcher.getPacket(CHANNEL, bytes.toByteArray()));
        } catch (IOException exception) {
            // The UI keeps its previous table when the packet cannot be sent.
        }
    }

    private static void sendToServer(byte[] payload) {
        PacketDispatcher.sendPacketToServer(PacketDispatcher.getPacket(CHANNEL, payload));
    }

    private static void writeString(DataOutputStream out, String value) throws IOException {
        out.writeUTF(value == null ? "" : value);
    }

    @Override
    public void onPacketData(INetworkManager manager, Packet250CustomPayload packet,
                             Player player) {
        if (packet == null || !CHANNEL.equals(packet.channel) || packet.data == null) {
            return;
        }
        DataInputStream in = new DataInputStream(new ByteArrayInputStream(packet.data));
        try {
            byte opcode = in.readByte();
            if (opcode == OP_DATA) {
                String table = in.readUTF();
                String json = in.readUTF();
                try {
                    Class<?> type = Class.forName("com.bandybus.infwhat.client.LootStudioClient");
                    type.getMethod("handleData", String.class, String.class)
                            .invoke(null, table, json);
                } catch (ReflectiveOperationException ignored) {
                    // Client handler absent on a dedicated server.
                }
                return;
            }
            if (!(player instanceof EntityPlayerMP)) {
                return;
            }
            EntityPlayerMP sender = (EntityPlayerMP) player;
            if (opcode == OP_ACTION) {
                String action = in.readUTF();
                String entity = in.readUTF();
                String item = in.readUTF();
                String name = in.readUTF();
                int index = in.readInt();
                int weight = in.readInt();
                int min = in.readInt();
                int max = in.readInt();
                LootStudioServerActions.handleAction(sender, action, entity, item, name, index,
                        weight, min, max);
            } else if (opcode == OP_SAVE_JSON) {
                String entity = in.readUTF();
                String json = in.readUTF();
                LootStudioServerActions.handleSaveJson(sender, entity, json);
            }
        } catch (IOException exception) {
            // A malformed packet is dropped.
        }
    }
}
