package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.loot.LootStudioService;
import com.bandybus.infwhat.util.Chat;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.WorldServer;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;

import java.util.Locale;

/** Client -> server Loot Studio action (read/add/update/delete/clear/reset/reload). */
public final class LootStudioActionMessage implements IMessage {

    private String action = "";
    private String entity = "";
    private String item = "";
    private String name = "";
    private int index;
    private int weight;
    private int min;
    private int max;

    public LootStudioActionMessage() {
    }

    public LootStudioActionMessage(String action, String entity, String item, String name,
                                   int index, int weight, int min, int max) {
        this.action = action == null ? "" : action;
        this.entity = entity == null ? "" : entity;
        this.item = item == null ? "" : item;
        this.name = name == null ? "" : name;
        this.index = index;
        this.weight = weight;
        this.min = min;
        this.max = max;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.action = NetworkStringCodec.read(buf, 16);
        this.entity = NetworkStringCodec.read(buf, 128);
        this.item = NetworkStringCodec.read(buf, 128);
        this.name = NetworkStringCodec.read(buf, 128);
        this.index = buf.readInt();
        this.weight = buf.readInt();
        this.min = buf.readInt();
        this.max = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        NetworkStringCodec.write(buf, this.action, 16);
        NetworkStringCodec.write(buf, this.entity, 128);
        NetworkStringCodec.write(buf, this.item, 128);
        NetworkStringCodec.write(buf, this.name, 128);
        buf.writeInt(this.index);
        buf.writeInt(this.weight);
        buf.writeInt(this.min);
        buf.writeInt(this.max);
    }

    public static final class Handler
            implements IMessageHandler<LootStudioActionMessage, IMessage> {

        @Override
        public IMessage onMessage(final LootStudioActionMessage message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }
            ((WorldServer) player.worldObj).addScheduledTask(new Runnable() {
                @Override
                public void run() {
                    handle(message, player);
                }
            });
            return null;
        }
    }

    private static void handle(LootStudioActionMessage message, EntityPlayerMP player) {
        MinecraftServer server = MinecraftServer.getServer();
        if (server == null) {
            return;
        }
        try {
            String action = message.action == null ? "" : message.action.toLowerCase(Locale.ROOT);
            boolean readOnly = "read".equals(action) || "reload".equals(action);
            if (!readOnly && !player.canCommandSenderUseCommand(2, "infwhat")) {
                Chat.send(player, "[infwhat] loot error: permission denied");
                return;
            }
            if ("reload".equals(action)) {
                LootStudioService.reload(server);
                AuditLog.write(server, player.getCommandSenderName(), "loot_gui_reload", "loot_tables");
                return;
            }
            ResourceLocation table = LootStudioService.defaultLootTable(message.entity);
            if (table == null) {
                Chat.send(player, "[infwhat] loot error: unknown entity: " + message.entity);
                return;
            }
            if ("read".equals(action)) {
                ModNetworking.sendLootStudioData(player, table.toString(),
                        LootStudioService.readTableJson(server, table));
                return;
            }
            if ("add".equals(action) || "update".equals(action)) {
                if (Item.getByNameOrId(message.item) == null) {
                    throw new IllegalArgumentException("unknown item: " + message.item);
                }
                validate(message.weight, message.min, message.max);
            }
            if ("add".equals(action)) {
                LootStudioService.addSimpleEntry(server, table, message.item,
                        message.weight, message.min, message.max);
                AuditLog.write(server, player.getCommandSenderName(), "loot_gui_add", table
                        + " item=" + message.item + " weight=" + message.weight
                        + " count=" + message.min + ".." + message.max);
            } else if ("update".equals(action)) {
                LootStudioService.updateSimpleEntry(server, table, message.index, message.item,
                        message.weight, message.min, message.max);
                AuditLog.write(server, player.getCommandSenderName(), "loot_gui_update", table
                        + " index=" + message.index + " item=" + message.item
                        + " weight=" + message.weight);
            } else if ("delete".equals(action)) {
                LootStudioService.removeEntry(server, table, message.index);
                AuditLog.write(server, player.getCommandSenderName(), "loot_gui_delete",
                        table + " index=" + message.index);
            } else if ("clear".equals(action)) {
                LootStudioService.clear(server, table);
                AuditLog.write(server, player.getCommandSenderName(), "loot_gui_clear", table.toString());
            } else if ("reset".equals(action)) {
                boolean removed = LootStudioService.reset(server, table);
                AuditLog.write(server, player.getCommandSenderName(), "loot_gui_reset",
                        table + " removed=" + removed);
            } else {
                throw new IllegalArgumentException("unknown action: " + action);
            }
            ModNetworking.sendLootStudioData(player, table.toString(),
                    LootStudioService.readTableJson(server, table));
        } catch (Exception error) {
            String details = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            InfinityWhat.LOGGER.warn("Loot Studio action failed: {}", details, error);
            Chat.send(player, "[infwhat] loot error: " + details);
        }
    }

    private static void validate(int weight, int min, int max) {
        if (weight < 1 || weight > 1000) {
            throw new IllegalArgumentException("weight must be between 1 and 1000");
        }
        if (min < 1 || min > 64 || max < 1 || max > 64) {
            throw new IllegalArgumentException("count must be between 1 and 64");
        }
        if (min > max) {
            throw new IllegalArgumentException("min must be <= max");
        }
    }
}
