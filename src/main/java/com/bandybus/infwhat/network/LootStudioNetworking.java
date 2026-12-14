package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.core.registries.BuiltInRegistries;

import java.nio.charset.StandardCharsets;

/** Loot Studio packet handling, split out of ModNetworking so every version shares one implementation. */
public final class LootStudioNetworking {

    public static final ResourceLocation LOOT_STUDIO_ACTION =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_action");
    public static final ResourceLocation LOOT_STUDIO_DATA =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_data");
    public static final ResourceLocation LOOT_STUDIO_SAVE_JSON =
            new ResourceLocation(InfinityWhat.MOD_ID, "loot_studio_save_json");

    private LootStudioNetworking() {
    }

    public static void registerServer() {
        ServerPlayNetworking.registerGlobalReceiver(LOOT_STUDIO_ACTION,
                (server, player, handler, buffer, responseSender) -> {
                    LootStudioActionPacket packet;
                    try {
                        packet = LootStudioActionPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    server.execute(() -> handleLootStudioAction(player, packet));
                });
        ServerPlayNetworking.registerGlobalReceiver(LOOT_STUDIO_SAVE_JSON,
                (server, player, handler, buffer, responseSender) -> {
                    LootStudioSaveJsonPacket packet;
                    try {
                        packet = LootStudioSaveJsonPacket.decode(buffer);
                    } catch (RuntimeException invalid) {
                        return;
                    }
                    server.execute(() -> handleLootStudioSaveJson(player, packet));
                });
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int weight, int min, int max) {
        sendLootStudioAction(action, entity, item, name, -1, weight, min, max);
    }

    public static void sendLootStudioAction(String action, String entity, String item,
                                            String name, int index, int weight, int min, int max) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        LootStudioActionPacket.encode(new LootStudioActionPacket(action, entity, item, name,
                index, weight, min, max), buffer);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(LOOT_STUDIO_ACTION, buffer);
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        FriendlyByteBuf buffer = PacketByteBufs.create();
        LootStudioSaveJsonPacket.encode(new LootStudioSaveJsonPacket(entity, json), buffer);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(LOOT_STUDIO_SAVE_JSON, buffer);
    }

    private static void sendLootStudioData(ServerPlayer player, ResourceLocation table) {
        try {
            String json = LootStudioService.readTableJson(player.getServer(), table);
            FriendlyByteBuf buffer = PacketByteBufs.create();
            LootStudioDataPacket.encode(new LootStudioDataPacket(table.toString(), json), buffer);
            ServerPlayNetworking.send(player, LOOT_STUDIO_DATA, buffer);
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot read error: " + error.getMessage()), false);
        }
    }

    private static void handleLootStudioAction(ServerPlayer player, LootStudioActionPacket packet) {
        if (player == null) {
            return;
        }
        if (!ServerGovernance.canUse(player)) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot studio requires OP permission"), true);
            return;
        }
        try {
            String action = packet.action();
            if ("reload".equals(action)) {
                LootStudioService.reload(player.getServer());
                AuditLog.write(player.getServer(), player.getGameProfile().getName(),
                        "loot_reload", "gui");
                player.displayClientMessage(Component.literal(
                        "[infwhat] loot datapack reload requested"), false);
                return;
            }
            ResourceLocation entityId = ResourceLocation.tryParse(packet.entity());
            EntityType<?> type = entityId == null ? null
                    : BuiltInRegistries.ENTITY_TYPE.getOptional(entityId).orElse(null);
            if (type == null) {
                throw new IllegalArgumentException("unknown entity: " + packet.entity());
            }
            ResourceLocation table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                throw new IllegalArgumentException("entity has no default loot table");
            }
            if ("read".equals(action)) {
                sendLootStudioData(player, table);
                return;
            }
            String serverActor = player.getGameProfile().getName();
            switch (action) {
                case "add" -> {
                    ResourceLocation item = requireLootItem(packet.item());
                    requireLootCount(packet.min(), packet.max());
                    LootStudioService.addSimpleEntry(player.getServer(), table, item,
                            packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.getServer(), serverActor, "loot_add",
                            table + " item=" + item);
                }
                case "update" -> {
                    ResourceLocation item = requireLootItem(packet.item());
                    requireLootCount(packet.min(), packet.max());
                    LootStudioService.updateSimpleEntry(player.getServer(), table, packet.index(),
                            item, packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.getServer(), serverActor, "loot_update",
                            table + " index=" + packet.index() + " item=" + item);
                }
                case "delete" -> {
                    LootStudioService.removeEntry(player.getServer(), table, packet.index());
                    AuditLog.write(player.getServer(), serverActor, "loot_delete",
                            table + " index=" + packet.index());
                }
                case "export" -> {
                    LootStudioService.export(player.getServer(), table, packet.name());
                    AuditLog.write(player.getServer(), serverActor, "loot_export",
                            table + " -> " + packet.name());
                }
                case "import" -> {
                    LootStudioService.importJson(player.getServer(), table, packet.name());
                    AuditLog.write(player.getServer(), serverActor, "loot_import",
                            table + " <- " + packet.name());
                }
                case "set" -> {
                    ResourceLocation item = ResourceLocation.tryParse(packet.item());
                    if (item == null || !BuiltInRegistries.ITEM.getOptional(item).isPresent()) {
                        throw new IllegalArgumentException("unknown item: " + packet.item());
                    }
                    if (packet.min() > packet.max()) {
                        throw new IllegalArgumentException("min must be <= max");
                    }
                    LootStudioService.setSimpleDrop(player.getServer(), table, item,
                            packet.weight(), packet.min(), packet.max());
                    AuditLog.write(player.getServer(), serverActor, "loot_set",
                            table + " item=" + item);
                }
                case "clear" -> {
                    LootStudioService.clear(player.getServer(), table);
                    AuditLog.write(player.getServer(), serverActor, "loot_clear",
                            table.toString());
                }
                case "reset" -> {
                    LootStudioService.reset(player.getServer(), table);
                    AuditLog.write(player.getServer(), serverActor, "loot_reset",
                            table.toString());
                }
                default -> throw new IllegalArgumentException("unknown action: " + action);
            }
            if ("add".equals(action) || "update".equals(action) || "delete".equals(action)) {
                sendLootStudioData(player, table);
            }
            player.displayClientMessage(Component.literal("[infwhat] loot " + action
                    + " ok for " + table), false);
        } catch (Exception error) {
            String message = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            player.displayClientMessage(Component.literal("[infwhat] loot error: " + message), false);
            InfinityWhat.LOGGER.warn("Loot Studio GUI action failed: {}", message, error);
        }
    }

    private static ResourceLocation requireLootItem(String raw) {
        ResourceLocation item = ResourceLocation.tryParse(raw);
        if (item == null || !BuiltInRegistries.ITEM.getOptional(item).isPresent()) {
            throw new IllegalArgumentException("unknown item: " + raw);
        }
        return item;
    }

    private static void requireLootCount(int min, int max) {
        if (min < 1 || max < 1 || min > max) {
            throw new IllegalArgumentException("count must satisfy 1 <= min <= max");
        }
    }

    private static void handleLootStudioSaveJson(ServerPlayer player, LootStudioSaveJsonPacket packet) {
        if (player == null) {
            return;
        }
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot editing requires permission level 2"), false);
            return;
        }
        int byteLength = packet.json().getBytes(StandardCharsets.UTF_8).length;
        if (byteLength > 30000) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] loot JSON is too large to save; max ~30 KB"), false);
            return;
        }
        try {
            ResourceLocation entityId = ResourceLocation.tryParse(packet.entity());
            if (entityId == null) {
                throw new IllegalArgumentException("invalid entity id");
            }
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getOptional(entityId)
                    .orElseThrow(() -> new IllegalArgumentException("unknown entity"));
            ResourceLocation table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                player.displayClientMessage(Component.literal(
                        "[infwhat] entity has no loot table"), false);
                return;
            }
            LootStudioService.writeJsonOverride(player.getServer(), table, packet.json());
            AuditLog.write(player.getServer(), player.getGameProfile().getName(),
                    "loot_save_json", table + " bytes=" + byteLength);
            player.displayClientMessage(Component.literal("[infwhat] loot JSON saved"), true);
        } catch (Exception error) {
            player.displayClientMessage(Component.literal(
                    "[infwhat] JSON save failed: " + error.getMessage()), false);
        }
    }
}
