package com.bandybus.infwhat.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

/**
 * Server -> client Loot Studio table data, split into chunks. 1.12's custom payload limit and
 * ByteBufUtils' 2-byte string lengths make a single large packet unreliable, so the client
 * reassembles the chunks before handing the JSON to the screen.
 */
public final class LootStudioDataMessage implements IMessage {

    private String table = "";
    private int index;
    private int total;
    private String chunk = "";

    public LootStudioDataMessage() {
    }

    public LootStudioDataMessage(String table, int index, int total, String chunk) {
        this.table = table == null ? "" : table;
        this.index = index;
        this.total = total;
        this.chunk = chunk == null ? "" : chunk;
    }

    public String table() {
        return table;
    }

    public int index() {
        return index;
    }

    public int total() {
        return total;
    }

    public String chunk() {
        return chunk;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.table = NetworkStringCodec.read(buf, 128);
        this.index = buf.readInt();
        this.total = buf.readInt();
        this.chunk = NetworkStringCodec.read(buf, 6000);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkStringCodec.write(buf, this.table, 128);
        buf.writeInt(this.index);
        buf.writeInt(this.total);
        NetworkStringCodec.write(buf, this.chunk, 6000);
    }

    public static final class Handler implements IMessageHandler<LootStudioDataMessage, IMessage> {

        @Override
        public IMessage onMessage(final LootStudioDataMessage message, MessageContext ctx) {
            // Reflection keeps the dedicated server from ever resolving client-only classes.
            try {
                Class<?> type = Class.forName(
                        "com.bandybus.infwhat.client.LootStudioClient");
                type.getMethod("acceptChunk", String.class, int.class, int.class, String.class)
                        .invoke(null, message.table, message.index, message.total, message.chunk);
            } catch (ReflectiveOperationException ignored) {
                // Client handler absent on a dedicated server; nothing to do.
            }
            return null;
        }
    }
}
