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
import net.minecraftforge.fml.common.registry.ForgeRegistries;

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
        this.action = NetworkStringCodec.read(buf, 32);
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
        NetworkStringCodec.write(buf, this.action, 32);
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

        private static void handle(LootStudioActionMessage message, EntityPlayerMP player) {
            MinecraftServer server = player.getServer();
            if (server == null) {
                return;
            }
            ResourceLocation entityId;
            try {
                entityId = new ResourceLocation(message.entity);
            } catch (RuntimeException error) {
                player.sendMessage(new TextComponentString("[infwhat] loot error: invalid entity id"));
                return;
            }
            if (EntityList.getClass(entityId) == null) {
                player.sendMessage(new TextComponentString("[infwhat] loot error: unknown entity"));
                return;
            }
            ResourceLocation tableId = LootStudioService.defaultLootTable(entityId, player.getServerWorld());
            if (tableId == null) {
                return;
            }
            try {
                handleAction(player, server, tableId, message);
            } catch (Exception error) {
                String text = error.getMessage() == null
                        ? error.getClass().getSimpleName() : error.getMessage();
                player.sendMessage(new TextComponentString("[infwhat] loot error: " + text));
            }
        }

        private static void handleAction(EntityPlayerMP player, MinecraftServer server,
                                         ResourceLocation tableId, LootStudioActionMessage message)
                throws Exception {
            String action = message.action() == null ? "" : message.action();
            if ("read".equals(action)) {
                send(player, tableId, server);
            } else if ("add".equals(action)) {
                ResourceLocation item = validItem(message.item());
                validateCount(message.weight(), message.min(), message.max());
                LootStudioService.addSimpleEntry(server, tableId, item,
                        message.weight(), message.min(), message.max());
                send(player, tableId, server);
            } else if ("update".equals(action)) {
                ResourceLocation item = validItem(message.item());
                validateCount(message.weight(), message.min(), message.max());
                LootStudioService.updateSimpleEntry(server, tableId, message.index(), item,
                        message.weight(), message.min(), message.max());
                send(player, tableId, server);
            } else if ("delete".equals(action)) {
                LootStudioService.removeEntry(server, tableId, message.index());
                send(player, tableId, server);
            } else if ("clear".equals(action)) {
                LootStudioService.clear(server, tableId);
                send(player, tableId, server);
            } else if ("reset".equals(action)) {
                LootStudioService.reset(server, tableId);
                send(player, tableId, server);
            } else if ("reload".equals(action)) {
                LootStudioService.reload(server);
            } else {
                throw new IllegalArgumentException("unknown action: " + action);
            }
        }

        private static ResourceLocation validItem(String text) {
            ResourceLocation item = new ResourceLocation(text == null ? "" : text);
            if (!ForgeRegistries.ITEMS.containsKey(item)) {
                throw new IllegalArgumentException("unknown item: " + item);
            }
            return item;
        }

        private static void validateCount(int weight, int min, int max) {
            if (weight < 1 || weight > 1000) {
                throw new IllegalArgumentException("weight must be between 1 and 1000");
            }
            if (min < 1 || min > 64 || max < 1 || max > 64) {
                throw new IllegalArgumentException("min/max must be between 1 and 64");
            }
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
        }

        private static void send(EntityPlayerMP player, ResourceLocation tableId, MinecraftServer server)
                throws Exception {
            ModNetworking.sendLootStudioData(player, tableId.toString(),
                    LootStudioService.readTableJson(server, tableId));
        }
    }
}
