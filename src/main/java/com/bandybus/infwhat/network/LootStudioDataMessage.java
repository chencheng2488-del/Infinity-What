package com.bandybus.infwhat.network;

import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;

/** Server -> client Loot Studio table data. */
public final class LootStudioDataMessage implements IMessage {

    private String table;
    private String json;

    public LootStudioDataMessage() {
    }

    public LootStudioDataMessage(String table, String json) {
        this.table = table;
        this.json = json;
    }

    public String table() {
        return table;
    }

    public String json() {
        return json;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.table = ByteBufUtils.readUTF8String(buf);
        this.json = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, table == null ? "" : table);
        ByteBufUtils.writeUTF8String(buf, json == null ? "{}" : json);
    }

    public static final class Handler implements IMessageHandler<LootStudioDataMessage, IMessage> {

        @Override
        public IMessage onMessage(LootStudioDataMessage message, MessageContext ctx) {
            // Reflection keeps the dedicated server from resolving client-only classes.
            try {
                Class<?> type = Class.forName("com.bandybus.infwhat.client.LootStudioClient");
                type.getMethod("handleData", String.class, String.class)
                        .invoke(null, message.table(), message.json());
            } catch (ReflectiveOperationException ignored) {
                // Client handler absent on a dedicated server; nothing to do.
            }
            return null;
        }
    }
}
