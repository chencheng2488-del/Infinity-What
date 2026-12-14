package com.bandybus.infwhat.network;

import com.bandybus.infwhat.loot.LootStudioService;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Client -> server raw JSON save for the Loot Studio editor, split into chunks because 1.12's
 * CPacketCustomPayload is capped at 32767 bytes. The server reassembles per player and only
 * validates/writes the finished document.
 */
public final class LootStudioSaveJsonMessage implements IMessage {

    private static final long PENDING_TIMEOUT_MS = 120000L;

    private String entity = "";
    private int index;
    private int total;
    private String chunk = "";

    public LootStudioSaveJsonMessage() {
    }

    public LootStudioSaveJsonMessage(String entity, int index, int total, String chunk) {
        this.entity = entity == null ? "" : entity;
        this.index = index;
        this.total = total;
        this.chunk = chunk == null ? "" : chunk;
    }

    public String entity() {
        return entity;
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
        this.entity = NetworkStringCodec.read(buf, 128);
        this.index = buf.readInt();
        this.total = buf.readInt();
        this.chunk = NetworkStringCodec.read(buf, 6000);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkStringCodec.write(buf, this.entity, 128);
        buf.writeInt(this.index);
        buf.writeInt(this.total);
        NetworkStringCodec.write(buf, this.chunk, 6000);
    }

    public static final class Handler
            implements IMessageHandler<LootStudioSaveJsonMessage, IMessage> {

        private static final Map<UUID, PendingSave> PENDING = new HashMap<UUID, PendingSave>();

        @Override
        public IMessage onMessage(final LootStudioSaveJsonMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            if (player == null) {
                return null;
            }
            player.getServerWorld().addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    handle(message, player);
                }
            });
            return null;
        }

        private static void handle(LootStudioSaveJsonMessage message, EntityPlayerMP player) {
            long now = System.currentTimeMillis();
            Iterator<Map.Entry<UUID, PendingSave>> iterator = PENDING.entrySet().iterator();
            while (iterator.hasNext()) {
                if (now - iterator.next().getValue().created > PENDING_TIMEOUT_MS) {
                    iterator.remove();
                }
            }
            if (message.total < 1 || message.total > 512 || message.index < 0
                    || message.index >= message.total) {
                player.sendMessage(new TextComponentString("[infwhat] JSON save failed: bad chunk"));
                return;
            }
            UUID key = player.getUniqueID();
            PendingSave pending = PENDING.get(key);
            if (message.index == 0) {
                pending = new PendingSave(message.total, message.entity);
                PENDING.put(key, pending);
            } else if (pending == null || pending.total != message.total
                    || !pending.entity.equals(message.entity)) {
                PENDING.remove(key);
                player.sendMessage(new TextComponentString(
                        "[infwhat] JSON save failed: missing earlier chunk"));
                return;
            }
            if (!pending.received[message.index]) {
                pending.received[message.index] = true;
                pending.parts[message.index] = message.chunk;
                pending.count++;
            }
            if (pending.count < pending.total) {
                return;
            }
            PENDING.remove(key);
            StringBuilder json = new StringBuilder();
            for (String part : pending.parts) {
                json.append(part == null ? "" : part);
            }
            try {
                MinecraftServer server = player.getServer();
                if (server == null) {
                    return;
                }
                ResourceLocation entityId = new ResourceLocation(pending.entity);
                if (EntityList.getClass(entityId) == null) {
                    player.sendMessage(new TextComponentString(
                            "[infwhat] JSON save failed: unknown entity"));
                    return;
                }
                ResourceLocation table = LootStudioService.defaultLootTable(
                        entityId, player.getServerWorld());
                if (table == null) {
                    player.sendMessage(new TextComponentString(
                            "[infwhat] JSON save failed: entity has no default loot table"));
                    return;
                }
                LootStudioService.writeJsonOverride(server, table, json.toString());
                player.sendMessage(new TextComponentString("[infwhat] loot JSON saved"));
            } catch (Exception error) {
                String text = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
                player.sendMessage(new TextComponentString("[infwhat] JSON save failed: " + text));
            }
        }

        private static final class PendingSave {
            private final int total;
            private final String entity;
            private final String[] parts;
            private final boolean[] received;
            private final long created = System.currentTimeMillis();
            private int count;

            private PendingSave(int total, String entity) {
                this.total = total;
                this.entity = entity == null ? "" : entity;
                this.parts = new String[total];
                this.received = new boolean[total];
            }
        }
    }
}
