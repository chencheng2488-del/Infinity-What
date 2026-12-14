package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.loot.LootStudioService;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;

import java.nio.charset.Charset;

/** Client -> server raw JSON save from the Loot Studio JSON editor. */
public final class LootStudioSaveJsonMessage implements IMessage {

    private static final int MAX_JSON_BYTES = 30000;
    private static final Charset UTF_8 = Charset.forName("UTF-8");

    private String entity;
    private String json;

    public LootStudioSaveJsonMessage() {
    }

    public LootStudioSaveJsonMessage(String entity, String json) {
        this.entity = entity;
        this.json = json;
    }

    public String entity() {
        return entity;
    }

    public String json() {
        return json;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.entity = ByteBufUtils.readUTF8String(buf);
        this.json = ByteBufUtils.readUTF8String(buf);
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, entity == null ? "" : entity);
        ByteBufUtils.writeUTF8String(buf, json == null ? "{}" : json);
    }

    public static final class Handler
            implements IMessageHandler<LootStudioSaveJsonMessage, IMessage> {

        @Override
        public IMessage onMessage(LootStudioSaveJsonMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }
            if (!player.canCommandSenderUseCommand(2, "")) {
                player.addChatMessage(new ChatComponentText(
                        "[infwhat] loot JSON editing requires permission level 2"));
                return null;
            }
            String json = message.json();
            if (json == null || json.getBytes(UTF_8).length > MAX_JSON_BYTES) {
                player.addChatMessage(new ChatComponentText(
                        "[infwhat] loot JSON is too large to save; max ~30 KB"));
                return null;
            }
            MinecraftServer server = MinecraftServer.getServer();
            try {
                String table = LootStudioService.defaultLootTable(message.entity());
                if (table == null) {
                    throw new IllegalArgumentException("unknown entity: " + message.entity());
                }
                LootStudioService.writeJsonOverride(server, table, json);
                AuditLog.write(server, player.getCommandSenderName(), "loot_save_json",
                        table + " bytes=" + json.getBytes(UTF_8).length);
                player.addChatMessage(new ChatComponentText("[infwhat] loot JSON saved"));
            } catch (Exception error) {
                String detail = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
                InfinityWhat.LOGGER.warn("Loot Studio JSON save failed: " + detail);
                player.addChatMessage(new ChatComponentText(
                        "[infwhat] JSON save failed: " + detail));
            }
            return null;
        }
    }
}
