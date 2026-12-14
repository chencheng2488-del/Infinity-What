package com.bandybus.infwhat.network;

import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootItemRegistry;
import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;

import java.nio.charset.Charset;

/**
 * Server-side validation for Loot Studio network actions (1.6.4).
 *
 * <p>1.6.4 has no SimpleNetworkWrapper packet classes, so both the packet reader
 * ({@code LootStudioNetworking}) and this validator work on plain strings/ints. Every action is
 * permission-checked, range-checked and audited before a file is touched, mirroring the
 * 1.20.1 Forge handler.</p>
 */
public final class LootStudioServerActions {

    private static final int MAX_JSON_BYTES = 30000;
    private static final Charset UTF_8 = Charset.forName("UTF-8");

    private LootStudioServerActions() {
    }

    public static void handleAction(EntityPlayerMP player, String action, String entity,
                                    String item, String name, int index, int weight, int min,
                                    int max) {
        MinecraftServer server = MinecraftServer.getServer();
        if (!ServerGovernance.canUse(player)) {
            chat(player, "[infwhat] loot studio requires OP permission");
            return;
        }
        String actor = player.getCommandSenderName();
        try {
            if ("reload".equals(action)) {
                LootStudioService.reload(server);
                AuditLog.write(server, actor, "loot_reload", "gui");
                chat(player, "[infwhat] loot overrides are applied live");
                return;
            }
            String table = LootStudioService.defaultLootTable(entity);
            if (table == null) {
                throw new IllegalArgumentException("unknown entity: " + entity);
            }
            if ("read".equals(action)) {
                sendData(player, table);
                return;
            }
            if ("add".equals(action)) {
                requireItem(item);
                requireCount(weight, min, max);
                LootStudioService.addSimpleEntry(server, table, item, weight, min, max);
                AuditLog.write(server, actor, "loot_add", table + " item=" + item);
            } else if ("update".equals(action)) {
                requireItem(item);
                requireCount(weight, min, max);
                LootStudioService.updateSimpleEntry(server, table, index, item, weight, min, max);
                AuditLog.write(server, actor, "loot_update", table + " index=" + index
                        + " item=" + item);
            } else if ("delete".equals(action)) {
                LootStudioService.removeEntry(server, table, index);
                AuditLog.write(server, actor, "loot_delete", table + " index=" + index);
            } else if ("export".equals(action)) {
                LootStudioService.export(server, table, name);
                AuditLog.write(server, actor, "loot_export", table + " -> " + name);
            } else if ("import".equals(action)) {
                LootStudioService.importJson(server, table, name);
                AuditLog.write(server, actor, "loot_import", table + " <- " + name);
            } else if ("set".equals(action)) {
                requireItem(item);
                requireCount(weight, min, max);
                LootStudioService.setSimpleDrop(server, table, item, weight, min, max);
                AuditLog.write(server, actor, "loot_set", table + " item=" + item);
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
            chat(player, "[infwhat] loot " + action + " ok for " + table);
        } catch (Exception error) {
            String detail = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            chat(player, "[infwhat] loot error: " + detail);
        }
    }

    public static void handleSaveJson(EntityPlayerMP player, String entity, String json) {
        if (!player.canCommandSenderUseCommand(2, "")) {
            chat(player, "[infwhat] loot JSON editing requires permission level 2");
            return;
        }
        if (json == null || json.getBytes(UTF_8).length > MAX_JSON_BYTES) {
            chat(player, "[infwhat] loot JSON is too large to save; max ~30 KB");
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        try {
            String table = LootStudioService.defaultLootTable(entity);
            if (table == null) {
                throw new IllegalArgumentException("unknown entity: " + entity);
            }
            LootStudioService.writeJsonOverride(server, table, json);
            AuditLog.write(server, player.getCommandSenderName(), "loot_save_json",
                    table + " bytes=" + json.getBytes(UTF_8).length);
            chat(player, "[infwhat] loot JSON saved");
        } catch (Exception error) {
            String detail = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            chat(player, "[infwhat] JSON save failed: " + detail);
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
            LootStudioNetworking.sendData(player, table, json);
        } catch (Exception error) {
            String detail = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            chat(player, "[infwhat] loot read error: " + detail);
        }
    }

    private static void chat(EntityPlayerMP player, String message) {
        player.addChatMessage(message);
    }
}
