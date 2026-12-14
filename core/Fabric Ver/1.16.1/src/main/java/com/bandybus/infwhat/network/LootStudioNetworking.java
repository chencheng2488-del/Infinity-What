package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioService;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.class_1299;
import net.minecraft.class_2378;
import net.minecraft.class_2540;
import net.minecraft.class_2585;
import net.minecraft.class_2960;
import net.minecraft.class_3222;
import java.nio.charset.StandardCharsets;

/** Loot Studio packet handling, split out of ModNetworking so every version shares one implementation. */
public final class LootStudioNetworking {

    public static final class_2960 LOOT_STUDIO_ACTION =
            new class_2960(InfinityWhat.MOD_ID, "loot_studio_action");
    public static final class_2960 LOOT_STUDIO_DATA =
            new class_2960(InfinityWhat.MOD_ID, "loot_studio_data");
    public static final class_2960 LOOT_STUDIO_SAVE_JSON =
            new class_2960(InfinityWhat.MOD_ID, "loot_studio_save_json");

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
        class_2540 buffer = PacketByteBufs.create();
        LootStudioActionPacket.encode(new LootStudioActionPacket(action, entity, item, name,
                index, weight, min, max), buffer);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(LOOT_STUDIO_ACTION, buffer);
    }

    public static void sendLootStudioSaveJson(String entity, String json) {
        class_2540 buffer = PacketByteBufs.create();
        LootStudioSaveJsonPacket.encode(new LootStudioSaveJsonPacket(entity, json), buffer);
        net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking.send(LOOT_STUDIO_SAVE_JSON, buffer);
    }

    private static void sendLootStudioData(class_3222 player, class_2960 table) {
        try {
            String json = LootStudioService.readTableJson(player.method_5682(), table);
            class_2540 buffer = PacketByteBufs.create();
            LootStudioDataPacket.encode(new LootStudioDataPacket(table.toString(), json), buffer);
            ServerPlayNetworking.send(player, LOOT_STUDIO_DATA, buffer);
        } catch (Exception error) {
            player.method_7353(new class_2585(
                    "[infwhat] loot read error: " + error.getMessage()), false);
        }
    }

    private static void handleLootStudioAction(class_3222 player, LootStudioActionPacket packet) {
        if (player == null) {
            return;
        }
        if (!ServerGovernance.canUse(player)) {
            player.method_7353(new class_2585(
                    "[infwhat] loot studio requires OP permission"), true);
            return;
        }
        try {
            String action = packet.action();
            if ("reload".equals(action)) {
                LootStudioService.reload(player.method_5682());
                AuditLog.write(player.method_5682(), player.method_7334().getName(),
                        "loot_reload", "gui");
                player.method_7353(new class_2585(
                        "[infwhat] loot datapack reload requested"), false);
                return;
            }
            class_2960 entityId = class_2960.method_12829(packet.entity());
            class_1299<?> type = entityId == null ? null
                    : class_2378.field_11145.method_17966(entityId).orElse(null);
            if (type == null) {
                throw new IllegalArgumentException("unknown entity: " + packet.entity());
            }
            class_2960 table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                throw new IllegalArgumentException("entity has no default loot table");
            }
            if ("read".equals(action)) {
                sendLootStudioData(player, table);
                return;
            }
            String serverActor = player.method_7334().getName();
            if ("add".equals(action)) {
                class_2960 item = requireLootItem(packet.item());
                requireLootCount(packet.min(), packet.max());
                LootStudioService.addSimpleEntry(player.method_5682(), table, item,
                        packet.weight(), packet.min(), packet.max());
                AuditLog.write(player.method_5682(), serverActor, "loot_add",
                        table + " item=" + item);
            } else if ("update".equals(action)) {
                class_2960 item = requireLootItem(packet.item());
                requireLootCount(packet.min(), packet.max());
                LootStudioService.updateSimpleEntry(player.method_5682(), table, packet.index(),
                        item, packet.weight(), packet.min(), packet.max());
                AuditLog.write(player.method_5682(), serverActor, "loot_update",
                        table + " index=" + packet.index() + " item=" + item);
            } else if ("delete".equals(action)) {
                LootStudioService.removeEntry(player.method_5682(), table, packet.index());
                AuditLog.write(player.method_5682(), serverActor, "loot_delete",
                        table + " index=" + packet.index());
            } else if ("export".equals(action)) {
                LootStudioService.export(player.method_5682(), table, packet.name());
                AuditLog.write(player.method_5682(), serverActor, "loot_export",
                        table + " -> " + packet.name());
            } else if ("import".equals(action)) {
                LootStudioService.importJson(player.method_5682(), table, packet.name());
                AuditLog.write(player.method_5682(), serverActor, "loot_import",
                        table + " <- " + packet.name());
            } else if ("set".equals(action)) {
                class_2960 item = class_2960.method_12829(packet.item());
                if (item == null || !class_2378.field_11142.method_17966(item).isPresent()) {
                    throw new IllegalArgumentException("unknown item: " + packet.item());
                }
                if (packet.min() > packet.max()) {
                    throw new IllegalArgumentException("min must be <= max");
                }
                LootStudioService.setSimpleDrop(player.method_5682(), table, item,
                        packet.weight(), packet.min(), packet.max());
                AuditLog.write(player.method_5682(), serverActor, "loot_set",
                        table + " item=" + item);
            } else if ("clear".equals(action)) {
                LootStudioService.clear(player.method_5682(), table);
                AuditLog.write(player.method_5682(), serverActor, "loot_clear",
                        table.toString());
            } else if ("reset".equals(action)) {
                LootStudioService.reset(player.method_5682(), table);
                AuditLog.write(player.method_5682(), serverActor, "loot_reset",
                        table.toString());
            } else {
                throw new IllegalArgumentException("unknown action: " + action);
            }
            if ("add".equals(action) || "update".equals(action) || "delete".equals(action)) {
                sendLootStudioData(player, table);
            }
            player.method_7353(new class_2585("[infwhat] loot " + action
                    + " ok for " + table), false);
        } catch (Exception error) {
            String message = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            player.method_7353(new class_2585("[infwhat] loot error: " + message), false);
            InfinityWhat.LOGGER.warn("Loot Studio GUI action failed: {}", message, error);
        }
    }

    private static class_2960 requireLootItem(String raw) {
        class_2960 item = class_2960.method_12829(raw);
        if (item == null || !class_2378.field_11142.method_17966(item).isPresent()) {
            throw new IllegalArgumentException("unknown item: " + raw);
        }
        return item;
    }

    private static void requireLootCount(int min, int max) {
        if (min < 1 || max < 1 || min > max) {
            throw new IllegalArgumentException("count must satisfy 1 <= min <= max");
        }
    }

    private static void handleLootStudioSaveJson(class_3222 player, LootStudioSaveJsonPacket packet) {
        if (player == null) {
            return;
        }
        if (!player.method_5687(2)) {
            player.method_7353(new class_2585(
                    "[infwhat] loot editing requires permission level 2"), false);
            return;
        }
        int byteLength = packet.json().getBytes(StandardCharsets.UTF_8).length;
        if (byteLength > 30000) {
            player.method_7353(new class_2585(
                    "[infwhat] loot JSON is too large to save; max ~30 KB"), false);
            return;
        }
        try {
            class_2960 entityId = class_2960.method_12829(packet.entity());
            if (entityId == null) {
                throw new IllegalArgumentException("invalid entity id");
            }
            class_1299<?> type = class_2378.field_11145.method_17966(entityId)
                    .orElseThrow(() -> new IllegalArgumentException("unknown entity"));
            class_2960 table = LootStudioService.defaultLootTable(type);
            if (table == null) {
                player.method_7353(new class_2585(
                        "[infwhat] entity has no loot table"), false);
                return;
            }
            LootStudioService.writeJsonOverride(player.method_5682(), table, packet.json());
            AuditLog.write(player.method_5682(), player.method_7334().getName(),
                    "loot_save_json", table + " bytes=" + byteLength);
            player.method_7353(new class_2585("[infwhat] loot JSON saved"), true);
        } catch (Exception error) {
            player.method_7353(new class_2585(
                    "[infwhat] JSON save failed: " + error.getMessage()), false);
        }
    }
}
