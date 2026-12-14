package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootItemRegistry;
import com.bandybus.infwhat.loot.LootStudioService;
import cpw.mods.fml.common.network.ByteBufUtils;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;
import io.netty.buffer.ByteBuf;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatComponentText;

/**
 * Client -> server Loot Studio action (read/add/update/delete/export/import/set/clear/reset/
 * reload). Server-authoritative: every action is validated here before touching a file.
 */
public final class LootStudioActionMessage implements IMessage {

    private String action;
    private String entity;
    private String item;
    private String name;
    private int index;
    private int weight;
    private int min;
    private int max;

    public LootStudioActionMessage() {
    }

    public LootStudioActionMessage(String action, String entity, String item, String name,
                                   int index, int weight, int min, int max) {
        this.action = action;
        this.entity = entity;
        this.item = item;
        this.name = name;
        this.index = index;
        this.weight = weight;
        this.min = min;
        this.max = max;
    }

    public String action() {
        return action;
    }

    public String entity() {
        return entity;
    }

    public String item() {
        return item;
    }

    public String name() {
        return name;
    }

    public int index() {
        return index;
    }

    public int weight() {
        return weight;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    @Override
    public void fromBytes(ByteBuf buf) {
        this.action = ByteBufUtils.readUTF8String(buf);
        this.entity = ByteBufUtils.readUTF8String(buf);
        this.item = ByteBufUtils.readUTF8String(buf);
        this.name = ByteBufUtils.readUTF8String(buf);
        this.index = buf.readInt();
        this.weight = buf.readInt();
        this.min = buf.readInt();
        this.max = buf.readInt();
    }

    @Override
    public void toBytes(ByteBuf buf) {
        ByteBufUtils.writeUTF8String(buf, safe(action));
        ByteBufUtils.writeUTF8String(buf, safe(entity));
        ByteBufUtils.writeUTF8String(buf, safe(item));
        ByteBufUtils.writeUTF8String(buf, safe(name));
        buf.writeInt(index);
        buf.writeInt(weight);
        buf.writeInt(min);
        buf.writeInt(max);
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    public static final class Handler
            implements IMessageHandler<LootStudioActionMessage, IMessage> {

        @Override
        public IMessage onMessage(LootStudioActionMessage message, MessageContext ctx) {
            EntityPlayerMP player = ctx.getServerHandler().playerEntity;
            if (player == null) {
                return null;
            }
            handle(message, player);
            return null;
        }

        private static void handle(LootStudioActionMessage message, EntityPlayerMP player) {
            MinecraftServer server = MinecraftServer.getServer();
            if (!ServerGovernance.canUse(player)) {
                player.addChatMessage(new ChatComponentText(
                        "[infwhat] loot studio requires OP permission"));
                return;
            }
            String actor = player.getCommandSenderName();
            try {
                String action = message.action();
                if ("reload".equals(action)) {
                    LootStudioService.reload(server);
                    AuditLog.write(server, actor, "loot_reload", "gui");
                    player.addChatMessage(new ChatComponentText(
                            "[infwhat] loot overrides are applied live"));
                    return;
                }
                String table = LootStudioService.defaultLootTable(message.entity());
                if (table == null) {
                    throw new IllegalArgumentException("unknown entity: " + message.entity());
                }
                if ("read".equals(action)) {
                    sendData(player, table);
                    return;
                }
                if ("add".equals(action)) {
                    requireItem(message.item());
                    requireCount(message.weight(), message.min(), message.max());
                    LootStudioService.addSimpleEntry(server, table, message.item(),
                            message.weight(), message.min(), message.max());
                    AuditLog.write(server, actor, "loot_add",
                            table + " item=" + message.item());
                } else if ("update".equals(action)) {
                    requireItem(message.item());
                    requireCount(message.weight(), message.min(), message.max());
                    LootStudioService.updateSimpleEntry(server, table, message.index(),
                            message.item(), message.weight(), message.min(), message.max());
                    AuditLog.write(server, actor, "loot_update", table + " index="
                            + message.index() + " item=" + message.item());
                } else if ("delete".equals(action)) {
                    LootStudioService.removeEntry(server, table, message.index());
                    AuditLog.write(server, actor, "loot_delete",
                            table + " index=" + message.index());
                } else if ("export".equals(action)) {
                    LootStudioService.export(server, table, message.name());
                    AuditLog.write(server, actor, "loot_export",
                            table + " -> " + message.name());
                } else if ("import".equals(action)) {
                    LootStudioService.importJson(server, table, message.name());
                    AuditLog.write(server, actor, "loot_import",
                            table + " <- " + message.name());
                } else if ("set".equals(action)) {
                    requireItem(message.item());
                    requireCount(message.weight(), message.min(), message.max());
                    LootStudioService.setSimpleDrop(server, table, message.item(),
                            message.weight(), message.min(), message.max());
                    AuditLog.write(server, actor, "loot_set",
                            table + " item=" + message.item());
                } else if ("clear".equals(action)) {
                    LootStudioService.clear(server, table);
                    AuditLog.write(server, actor, "loot_clear", table);
                } else if ("reset".equals(action)) {
                    LootStudioService.reset(server, table);
                    AuditLog.write(server, actor, "loot_reset", table);
                } else {
                    throw new IllegalArgumentException("unknown action: " + action);
                }
                if ("add".equals(action) || "update".equals(action) || "delete".equals(action)) {
                    sendData(player, table);
                }
                player.addChatMessage(new ChatComponentText(
                        "[infwhat] loot " + action + " ok for " + table));
            } catch (Exception error) {
                String detail = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
                InfinityWhat.LOGGER.warn("Loot Studio GUI action failed: " + detail);
                player.addChatMessage(new ChatComponentText("[infwhat] loot error: " + detail));
            }
        }

        private static void requireItem(String raw) {
            if (!LootItemRegistry.exists(raw)) {
                throw new IllegalArgumentException("unknown item: " + raw);
            }
        }

        private static void requireCount(int weight, int min, int max) {
            if (weight < 1 || weight > 1000) {
                throw new IllegalArgumentException("weight must be between 1 and 1000");
            }
            if (min < 1 || max < 1 || min > max || max > 64) {
                throw new IllegalArgumentException("count must satisfy 1 <= min <= max <= 64");
            }
        }

        private static void sendData(EntityPlayerMP player, String table) {
            try {
                String json = LootStudioService.readTableJson(MinecraftServer.getServer(), table);
                ModNetworking.sendLootStudioData(player, table, json);
            } catch (Exception error) {
                String detail = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
                player.addChatMessage(new ChatComponentText(
                        "[infwhat] loot read error: " + detail));
            }
        }
    }
}
