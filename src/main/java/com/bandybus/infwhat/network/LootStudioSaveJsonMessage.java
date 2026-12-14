package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.util.Chat;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Client -> server chunk of the JSON editor document. */
public final class LootStudioSaveJsonMessage implements IMessage {

    private static final Object LOCK = new Object();
    private static final Map<UUID, String[]> PENDING = new HashMap<UUID, String[]>();

    private String entity = "";
    private int chunkIndex;
    private int chunkTotal;
    private String chunk = "";

    public LootStudioSaveJsonMessage() {
    }

    public LootStudioSaveJsonMessage(String entity, int chunkIndex, int chunkTotal, String chunk) {
        this.entity = entity == null ? "" : entity;
        this.chunkIndex = chunkIndex;
        this.chunkTotal = chunkTotal;
        this.chunk = chunk == null ? "" : chunk;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entity = NetworkStringCodec.read(buf, 128);
        this.chunkIndex = buf.readInt();
        this.chunkTotal = buf.readInt();
        this.chunk = NetworkStringCodec.read(buf, LootStudioWire.CHUNK_CHARS);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkStringCodec.write(buf, this.entity, 128);
        buf.writeInt(this.chunkIndex);
        buf.writeInt(this.chunkTotal);
        NetworkStringCodec.write(buf, this.chunk, LootStudioWire.CHUNK_CHARS);
    }

    public static final class Handler
            implements IMessageHandler<LootStudioSaveJsonMessage, IMessage> {

        @Override
        public IMessage onMessage(final LootStudioSaveJsonMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player != null) {
                receive(message, player);
            }
            return null;
        }
    }

    private static void receive(LootStudioSaveJsonMessage message, final EntityPlayerMP player) {
        if (!LootStudioWire.valid(message.chunkTotal, message.chunkIndex)) {
            return;
        }
        String assembled = null;
        UUID id = player.getUniqueID();
        synchronized (LOCK) {
            String[] chunks = PENDING.get(id);
            if (chunks == null || chunks.length != message.chunkTotal) {
                chunks = new String[message.chunkTotal];
                PENDING.put(id, chunks);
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
                PENDING.remove(id);
                assembled = LootStudioWire.join(parts);
            }
        }
        if (assembled == null) {
            return;
        }
        final String json = assembled;
        final String entity = message.entity;
        ((WorldServer) player.worldObj).addScheduledTask(new Runnable() {
            @Override
            public void run() {
                apply(player, entity, json);
            }
        });
    }

    private static void apply(EntityPlayerMP player, String entity, String json) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        try {
            if (!player.canCommandSenderUseCommand(2, "infwhat")) {
                Chat.send(player, "[infwhat] loot error: permission denied");
                return;
            }
            ResourceLocation table = LootStudioService.defaultLootTable(entity);
            if (table == null) {
                Chat.send(player, "[infwhat] loot error: unknown entity: " + entity);
                return;
            }
            LootStudioService.writeJsonOverride(server, table, json);
            AuditLog.write(server, player.getCommandSenderName(), "loot_json_save",
                    table + " chars=" + json.length());
            Chat.send(player, "[infwhat] loot JSON saved");
        } catch (Exception error) {
            String message = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            InfinityWhat.LOGGER.warn("Loot Studio JSON save failed: {}", message, error);
            Chat.send(player, "[infwhat] JSON save failed: " + message);
        }
    }
}
