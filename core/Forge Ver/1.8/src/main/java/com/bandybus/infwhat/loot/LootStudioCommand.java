package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.util.Chat;
import net.minecraft.command.ICommandSender;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;

import java.util.List;
import java.util.Locale;

/**
 * {@code /infwhat loot ...} arguments for the old command system.
 * The method returns the command result code (0 on failure).
 */
public final class LootStudioCommand {

    private LootStudioCommand() {
    }

    public static int handle(MinecraftServer server, ICommandSender sender, String[] args, int offset) {
        try {
            if (args.length <= offset) {
                list(sender);
                return 1;
            }
            String sub = args[offset].toLowerCase(Locale.ROOT);
            if ("list".equals(sub)) {
                list(sender);
                return 1;
            }
            if ("export".equals(sub)) {
                require(args, offset, 2, "export <entity> [name]");
                ResourceLocation table = table(args[offset + 1]);
                String name = args.length > offset + 2 ? args[offset + 2]
                        : table.getResourcePath().replace('/', '_');
                LootStudioService.export(server, table, name);
                AuditLog.write(server, sender.getCommandSenderName(), "loot_export", table + " -> " + name);
                Chat.send(sender, "[infwhat] exported " + table + " to "
                        + LootStudioService.safeName(name));
                return 1;
            }
            if ("import".equals(sub)) {
                require(args, offset, 3, "import <entity> <name>");
                ResourceLocation table = table(args[offset + 1]);
                String name = args[offset + 2];
                LootStudioService.importJson(server, table, name);
                AuditLog.write(server, sender.getCommandSenderName(), "loot_import", table + " <- " + name);
                Chat.send(sender, "[infwhat] imported " + name + " for " + table);
                return 1;
            }
            if ("set".equals(sub)) {
                require(args, offset, 6, "set <entity> <item> <weight> <min> <max>");
                ResourceLocation table = table(args[offset + 1]);
                String item = args[offset + 2];
                if (Item.getByNameOrId(item) == null) {
                    throw new IllegalArgumentException("unknown item: " + item);
                }
                int weight = parseInt(args[offset + 3], "weight");
                int min = parseInt(args[offset + 4], "min");
                int max = parseInt(args[offset + 5], "max");
                LootStudioService.setSimpleDrop(server, table, item, weight, min, max);
                AuditLog.write(server, sender.getCommandSenderName(), "loot_set",
                        table + " item=" + item + " weight=" + weight + " count=" + min + ".." + max);
                Chat.send(sender, "[infwhat] wrote loot override for " + table);
                return 1;
            }
            if ("clear".equals(sub)) {
                require(args, offset, 2, "clear <entity>");
                ResourceLocation table = table(args[offset + 1]);
                LootStudioService.clear(server, table);
                AuditLog.write(server, sender.getCommandSenderName(), "loot_clear", table.toString());
                Chat.send(sender, "[infwhat] cleared drops for " + table);
                return 1;
            }
            if ("reset".equals(sub)) {
                require(args, offset, 2, "reset <entity>");
                ResourceLocation table = table(args[offset + 1]);
                boolean removed = LootStudioService.reset(server, table);
                AuditLog.write(server, sender.getCommandSenderName(), "loot_reset", table.toString());
                Chat.send(sender, "[infwhat] reset " + table
                        + (removed ? " (override removed)" : " (no override found)"));
                return 1;
            }
            if ("reload".equals(sub)) {
                LootStudioService.reload(server);
                AuditLog.write(server, sender.getCommandSenderName(), "loot_reload", "loot_tables");
                Chat.send(sender, "[infwhat] loot tables reloaded");
                return 1;
            }
            Chat.send(sender, "[infwhat] usage: /infwhat loot "
                    + "<list|export|import|set|clear|reset|reload>");
            return 0;
        } catch (Exception error) {
            return fail(sender, error);
        }
    }

    private static void list(ICommandSender sender) {
        List<String> entities = LootStudioService.listEntities();
        StringBuilder text = new StringBuilder("[infwhat] loot entities: ").append(entities.size());
        int shown = Math.min(entities.size(), 30);
        for (int i = 0; i < shown; i++) {
            text.append('\n').append(entities.get(i));
        }
        if (entities.size() > shown) {
            text.append("\n... ").append(entities.size() - shown).append(" more");
        }
        Chat.send(sender, text.toString());
    }

    private static void require(String[] args, int offset, int count, String usage) {
        if (args.length < offset + count) {
            throw new IllegalArgumentException("usage: /infwhat loot " + usage);
        }
    }

    private static int parseInt(String value, String name) {
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(name + " must be a number");
        }
    }

    private static ResourceLocation table(String entity) {
        ResourceLocation table = LootStudioService.defaultLootTable(entity);
        if (table == null) {
            throw new IllegalArgumentException("unknown entity or no default loot table: " + entity);
        }
        return table;
    }

    private static int fail(ICommandSender sender, Exception error) {
        String message = error.getMessage() == null
                ? error.getClass().getSimpleName() : error.getMessage();
        InfinityWhat.LOGGER.warn("Loot Studio command failed: {}", message, error);
        Chat.send(sender, "[infwhat] loot error: " + message);
        return 0;
    }
}
