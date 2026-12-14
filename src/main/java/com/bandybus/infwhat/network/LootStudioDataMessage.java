package com.bandybus.infwhat.network;

import io.netty.buffer.ByteBuf;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Server -> client chunk of the effective loot-table JSON. */
public final class LootStudioDataMessage implements IMessage {

    private static final Object LOCK = new Object();
    private static final Map<String, String[]> PENDING = new HashMap<String, String[]>();

    private String table = "";
    private int chunkIndex;
    private int chunkTotal;
    private String chunk = "";

    public LootStudioDataMessage() {
    }

    public LootStudioDataMessage(String table, int chunkIndex, int chunkTotal, String chunk) {
        this.table = table == null ? "" : table;
        this.chunkIndex = chunkIndex;
        this.chunkTotal = chunkTotal;
        this.chunk = chunk == null ? "" : chunk;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.table = NetworkStringCodec.read(buf, 128);
        this.chunkIndex = buf.readInt();
        this.chunkTotal = buf.readInt();
        this.chunk = NetworkStringCodec.read(buf, LootStudioWire.CHUNK_CHARS);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkStringCodec.write(buf, this.table, 128);
        buf.writeInt(this.chunkIndex);
        buf.writeInt(this.chunkTotal);
        NetworkStringCodec.write(buf, this.chunk, LootStudioWire.CHUNK_CHARS);
    }

    public static final class Handler
            implements IMessageHandler<LootStudioDataMessage, IMessage> {

        @Override
        public IMessage onMessage(final LootStudioDataMessage message, MessageContext ctx) {
            receive(message);
            return null;
        }
    }

    private static void receive(LootStudioDataMessage message) {
        if (!LootStudioWire.valid(message.chunkTotal, message.chunkIndex)) {
            return;
        }
        String assembled = null;
        synchronized (LOCK) {
            String[] chunks = PENDING.get(message.table);
            if (chunks == null || chunks.length != message.chunkTotal) {
                chunks = new String[message.chunkTotal];
                PENDING.put(message.table, chunks);
            }
            chunks[message.chunkIndex] = message.chunk;
            boolean complete = true;
            List<String> parts = new ArrayList<String>();
            for (String part : chunks) {
                if (part == null) {
                    complete = false;
                    break;
                }
                parts.add(part);
            }
            if (complete) {
                PENDING.remove(message.table);
                assembled = LootStudioWire.join(parts);
            }
        }
        if (assembled == null) {
            return;
        }
        try {
            // Reflection keeps client-only classes off the dedicated server.
            Class<?> type = Class.forName("com.bandybus.infwhat.client.LootStudioClient");
            type.getMethod("scheduleHandleData", String.class, String.class)
                    .invoke(null, message.table, assembled);
        } catch (Throwable ignored) {
            // Client handler absent on a dedicated server; nothing to do.
        }
    }
}
