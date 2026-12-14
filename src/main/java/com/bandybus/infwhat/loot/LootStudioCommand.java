package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.Item;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.TextComponentString;
import net.minecraftforge.fml.common.registry.ForgeRegistries;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** {@code /infwhat loot ...} for 1.12 (args tree, no Brigadier). */
public final class LootStudioCommand {

    private static final List<String> SUBCOMMANDS = Arrays.asList(
            "list", "export", "import", "set", "clear", "reset", "reload");
    private static final String[] USAGE = {
            "loot list",
            "loot export <entity> [name]",
            "loot import <entity> <name>",
            "loot set <entity> <item> <weight> <min> <max>",
            "loot clear <entity>",
            "loot reset <entity>",
            "loot reload"
    };

    private LootStudioCommand() {
    }

    /** {@code args} are the arguments after {@code loot}. */
    public static void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length == 0) {
            throw new CommandException(usage());
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if ("list".equals(action)) {
            list(server, sender);
        } else if ("export".equals(action)) {
            export(server, sender, args);
        } else if ("import".equals(action)) {
            importJson(server, sender, args);
        } else if ("set".equals(action)) {
            set(server, sender, args);
        } else if ("clear".equals(action)) {
            clear(server, sender, args);
        } else if ("reset".equals(action)) {
            reset(server, sender, args);
        } else if ("reload".equals(action)) {
            reload(server, sender);
        } else {
            throw new CommandException(usage());
        }
    }

    private static String usage() {
        StringBuilder text = new StringBuilder("usage: /infwhat");
        for (String line : USAGE) {
            text.append("\n /infwhat ").append(line);
        }
        return text.toString();
    }

    private static void list(MinecraftServer server, ICommandSender sender) {
        List<ResourceLocation> entities = LootStudioService.listEntities(sender.getEntityWorld());
        StringBuilder text = new StringBuilder("[infwhat] loot entities: ").append(entities.size());
        int shown = Math.min(entities.size(), 30);
        for (int i = 0; i < shown; i++) {
            text.append('\n').append(entities.get(i));
        }
        if (entities.size() > shown) {
            text.append("\n... ").append(entities.size() - shown).append(" more");
        }
        sender.sendMessage(new TextComponentString(text.toString()));
    }

    private static void export(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length < 2 || args.length > 3) {
            throw new CommandException(usage());
        }
        ResourceLocation table = table(server, sender, args[1]);
        String name = args.length >= 3 ? args[2] : table.getPath().replace('/', '_');
        try {
            LootStudioService.export(server, table, name);
            AuditLog.write(server, sender.getName(), "loot_export", table + " -> " + name);
            sender.sendMessage(new TextComponentString("[infwhat] exported " + table + " to "
                    + LootStudioService.safeName(name)));
        } catch (Exception error) {
            throw fail(server, error);
        }
    }

    private static void importJson(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length != 3) {
            throw new CommandException(usage());
        }
        ResourceLocation table = table(server, sender, args[1]);
        String name = args[2];
        try {
            LootStudioService.importJson(server, table, name);
            AuditLog.write(server, sender.getName(), "loot_import", table + " <- " + name);
            sender.sendMessage(new TextComponentString("[infwhat] imported " + name + " for " + table));
        } catch (Exception error) {
            throw fail(server, error);
        }
    }

    private static void set(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length != 6) {
            throw new CommandException(usage());
        }
        ResourceLocation table = table(server, sender, args[1]);
        ResourceLocation item = resource(args[2], "item");
        if (!ForgeRegistries.ITEMS.containsKey(item)) {
            throw new CommandException("unknown item: " + item);
        }
        int weight = parseInt(args[3], 1, 1000, "weight");
        int min = parseInt(args[4], 1, 64, "min");
        int max = parseInt(args[5], 1, 64, "max");
        if (min > max) {
            throw new CommandException("min must be <= max");
        }
        try {
            LootStudioService.setSimpleDrop(server, table, item, weight, min, max);
            AuditLog.write(server, sender.getName(), "loot_set",
                    table + " item=" + item + " weight=" + weight + " count=" + min + ".." + max);
            sender.sendMessage(new TextComponentString("[infwhat] wrote loot override for " + table));
        } catch (Exception error) {
            throw fail(server, error);
        }
    }

    private static void clear(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length != 2) {
            throw new CommandException(usage());
        }
        ResourceLocation table = table(server, sender, args[1]);
        try {
            LootStudioService.clear(server, table);
            AuditLog.write(server, sender.getName(), "loot_clear", table.toString());
            sender.sendMessage(new TextComponentString("[infwhat] cleared drops for " + table));
        } catch (Exception error) {
            throw fail(server, error);
        }
    }

    private static void reset(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length != 2) {
            throw new CommandException(usage());
        }
        ResourceLocation table = table(server, sender, args[1]);
        try {
            boolean removed = LootStudioService.reset(server, table);
            AuditLog.write(server, sender.getName(), "loot_reset", table.toString());
            sender.sendMessage(new TextComponentString("[infwhat] reset " + table
                    + (removed ? " (override removed)" : " (no override found)")));
        } catch (Exception error) {
            throw fail(server, error);
        }
    }

    private static void reload(MinecraftServer server, ICommandSender sender) throws CommandException {
        try {
            LootStudioService.reload(server);
            AuditLog.write(server, sender.getName(), "loot_reload", "loot_tables");
            sender.sendMessage(new TextComponentString("[infwhat] loot reload requested"));
        } catch (Exception error) {
            throw fail(server, error);
        }
    }

    private static ResourceLocation table(MinecraftServer server, ICommandSender sender, String text)
            throws CommandException {
        ResourceLocation entityId = resource(text, "entity");
        ResourceLocation table = LootStudioService.defaultLootTable(entityId, sender.getEntityWorld());
        if (table == null) {
            throw new CommandException("entity has no default loot table: " + entityId);
        }
        return table;
    }

    private static ResourceLocation resource(String text, String what) throws CommandException {
        try {
            return new ResourceLocation(text);
        } catch (RuntimeException error) {
            throw new CommandException("invalid " + what + " id: " + text);
        }
    }

    private static int parseInt(String text, int min, int max, String what) throws CommandException {
        int value;
        try {
            value = Integer.parseInt(text);
        } catch (NumberFormatException error) {
            throw new CommandException(what + " must be an integer: " + text);
        }
        if (value < min || value > max) {
            throw new CommandException(what + " must be between " + min + " and " + max);
        }
        return value;
    }

    private static CommandException fail(MinecraftServer server, Exception error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        InfinityWhat.LOGGER.warn("Loot Studio command failed: {}", message, error);
        return new CommandException("loot error: " + message);
    }

    /** Tab completion for the arguments after {@code loot}. */
    public static List<String> getTabCompletions(MinecraftServer server, ICommandSender sender, String[] args) {
        List<String> result = new ArrayList<String>();
        if (args.length == 0) {
            return filter(SUBCOMMANDS, "");
        }
        String action = args[0].toLowerCase(Locale.ROOT);
        if (args.length == 1) {
            return filter(SUBCOMMANDS, args[0]);
        }
        if (args.length == 2 && ("export".equals(action) || "import".equals(action)
                || "set".equals(action) || "clear".equals(action) || "reset".equals(action))) {
            for (ResourceLocation id : LootStudioService.listEntities(sender.getEntityWorld())) {
                if (id.toString().startsWith(args[1])) {
                    result.add(id.toString());
                }
            }
            return result;
        }
        if (args.length == 3 && "set".equals(action)) {
            for (Item item : ForgeRegistries.ITEMS) {
                ResourceLocation key = ForgeRegistries.ITEMS.getKey(item);
                if (key != null && key.toString().startsWith(args[2])) {
                    result.add(key.toString());
                }
            }
            return result;
        }
        return result;
    }

    private static List<String> filter(List<String> values, String prefix) {
        List<String> result = new ArrayList<String>();
        for (String value : values) {
            if (value.startsWith(prefix)) {
                result.add(value);
            }
        }
        return result;
    }

    /** Unused helper kept so callers can validate a target player without touching internals. */
    @SuppressWarnings("unused")
    private static EntityPlayerMP player(MinecraftServer server, ICommandSender sender, String name)
            throws CommandException {
        return net.minecraft.command.CommandBase.getPlayer(server, sender, name);
    }
}
