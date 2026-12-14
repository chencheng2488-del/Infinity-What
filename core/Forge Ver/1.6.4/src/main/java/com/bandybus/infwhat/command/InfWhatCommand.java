package com.bandybus.infwhat.command;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorTileEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorTileEntity;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootItemRegistry;
import com.bandybus.infwhat.loot.LootStudioService;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ChatMessageComponent;
import net.minecraft.world.World;

import java.util.List;

/**
 * {@code /infwhat} administrative commands, permission level 2 (OP).
 *
 * <p>Tree: stats, inspect &lt;x&gt; &lt;y&gt; &lt;z&gt;, forceoff, reload and
 * loot list|export|import|set|clear|reset|reload.</p>
 */
public class InfWhatCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "infwhat";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "/infwhat <stats|inspect <x> <y> <z>|forceoff|reload|loot ...>";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) {
        if (args == null || args.length == 0) {
            reply(sender, getCommandUsage(sender));
            return;
        }
        String sub = args[0].toLowerCase();
        if ("stats".equals(sub)) {
            stats(sender);
        } else if ("inspect".equals(sub)) {
            inspect(sender, args);
        } else if ("forceoff".equals(sub)) {
            forceOff(sender);
        } else if ("reload".equals(sub)) {
            reload(sender);
        } else if ("loot".equals(sub)) {
            loot(sender, args);
        } else {
            reply(sender, getCommandUsage(sender));
        }
    }

    private static void stats(ICommandSender sender) {
        reply(sender, "[infwhat] governance="
                + (ServerGovernance.requireOp() ? "op-only" : "everyone")
                + " forceOff=" + ServerGovernance.isForceOff()
                + " dedicatedInfinite=" + ServerGovernance.dedicatedServerInfinite()
                + " dimensions={blacklist=" + ServerGovernance.dimensionBlacklist()
                + ", whitelist=" + ServerGovernance.dimensionWhitelist() + "}");
    }

    private static void inspect(ICommandSender sender, String[] args) {
        if (args.length < 4) {
            reply(sender, "usage: /infwhat inspect <x> <y> <z>");
            return;
        }
        int x;
        int y;
        int z;
        try {
            x = Integer.parseInt(args[1]);
            y = Integer.parseInt(args[2]);
            z = Integer.parseInt(args[3]);
        } catch (NumberFormatException error) {
            reply(sender, "[infwhat] coordinates must be integers");
            return;
        }
        World world = sender.getEntityWorld();
        if (world == null) {
            reply(sender, "[infwhat] no world available");
            return;
        }
        TileEntity tile = world.getBlockTileEntity(x, y, z);
        if (tile == null) {
            reply(sender, "[infwhat] no block entity at " + x + ", " + y + ", " + z);
            return;
        }
        String detail;
        if (tile instanceof InfItemGeneratorTileEntity) {
            InfItemGeneratorTileEntity item = (InfItemGeneratorTileEntity) tile;
            detail = "item infinite=" + item.isInfinite() + " rate=" + item.getTotalEffectiveRate();
        } else if (tile instanceof InfFluidGeneratorTileEntity) {
            InfFluidGeneratorTileEntity fluid = (InfFluidGeneratorTileEntity) tile;
            detail = "fluid infinite=" + fluid.isInfinite() + " rateMb="
                    + fluid.getTotalEffectiveRateMb();
        } else {
            reply(sender, "[infwhat] not an Infinity What generator: " + x + ", " + y + ", " + z);
            return;
        }
        reply(sender, "[infwhat] dim=" + world.provider.dimensionId + " (" + x + ", " + y + ", "
                + z + ") " + detail + " dimensionAllowed="
                + ServerGovernance.isDimensionAllowed(world));
    }

    private static void forceOff(ICommandSender sender) {
        boolean state = ServerGovernance.toggleForceOff();
        MinecraftServer server = MinecraftServer.getServer();
        AuditLog.write(server, sender.getCommandSenderName(), "forceoff", "state=" + state);
        reply(sender, "[infwhat] forceOff=" + state);
    }

    private static void reload(ICommandSender sender) {
        MinecraftServer server = MinecraftServer.getServer();
        boolean ok = ServerGovernance.reload(server);
        AuditLog.write(server, sender.getCommandSenderName(), "reload", "ok=" + ok);
        reply(sender, "[infwhat] reload " + (ok ? "ok" : "failed"));
    }

    private static void loot(ICommandSender sender, String[] args) {
        if (args.length < 2) {
            reply(sender, "usage: /infwhat loot <list|export|import|set|clear|reset|reload>");
            return;
        }
        MinecraftServer server = MinecraftServer.getServer();
        String action = args[1].toLowerCase();
        String actor = sender.getCommandSenderName();
        try {
            if ("list".equals(action)) {
                List<String> entities = LootStudioService.listEntities();
                StringBuilder text = new StringBuilder("[infwhat] loot entities: ")
                        .append(entities.size());
                int shown = Math.min(entities.size(), 30);
                for (int i = 0; i < shown; i++) {
                    text.append('\n').append(entities.get(i));
                }
                if (entities.size() > shown) {
                    text.append("\n... ").append(entities.size() - shown).append(" more");
                }
                reply(sender, text.toString());
                return;
            }
            if ("reload".equals(action)) {
                LootStudioService.reload(server);
                AuditLog.write(server, actor, "loot_reload", "command");
                reply(sender, "[infwhat] loot reload ok (overrides are applied live)");
                return;
            }
            if (args.length < 3) {
                throw new IllegalArgumentException("entity is required");
            }
            String table = LootStudioService.defaultLootTable(args[2]);
            if (table == null) {
                throw new IllegalArgumentException("unknown entity: " + args[2]);
            }
            if ("export".equals(action)) {
                String name = args.length >= 4 ? args[3] : table;
                LootStudioService.export(server, table, name);
                AuditLog.write(server, actor, "loot_export", table + " -> " + name);
                reply(sender, "[infwhat] exported " + table + " to "
                        + LootStudioService.safeName(name));
            } else if ("import".equals(action)) {
                if (args.length < 4) {
                    throw new IllegalArgumentException("name is required");
                }
                LootStudioService.importJson(server, table, args[3]);
                AuditLog.write(server, actor, "loot_import", table + " <- " + args[3]);
                reply(sender, "[infwhat] imported " + args[3] + " for " + table);
            } else if ("set".equals(action)) {
                if (args.length < 7) {
                    throw new IllegalArgumentException(
                            "usage: /infwhat loot set <entity> <item> <weight> <min> <max>");
                }
                String item = args[3];
                if (!LootItemRegistry.exists(item)) {
                    throw new IllegalArgumentException("unknown item: " + item);
                }
                int weight = parseInt(args[4], "weight", 1, 1000);
                int min = parseInt(args[5], "min", 1, 64);
                int max = parseInt(args[6], "max", 1, 64);
                if (min > max) {
                    throw new IllegalArgumentException("min must be <= max");
                }
                LootStudioService.setSimpleDrop(server, table, item, weight, min, max);
                AuditLog.write(server, actor, "loot_set",
                        table + " item=" + item + " weight=" + weight + " count=" + min + ".." + max);
                reply(sender, "[infwhat] wrote loot override for " + table);
            } else if ("clear".equals(action)) {
                LootStudioService.clear(server, table);
                AuditLog.write(server, actor, "loot_clear", table);
                reply(sender, "[infwhat] cleared drops for " + table);
            } else if ("reset".equals(action)) {
                boolean removed = LootStudioService.reset(server, table);
                AuditLog.write(server, actor, "loot_reset", table);
                reply(sender, "[infwhat] reset " + table
                        + (removed ? " (override removed)" : " (no override found)"));
            } else {
                throw new IllegalArgumentException("unknown loot action: " + action);
            }
        } catch (Exception error) {
            String message = error.getMessage() == null
                    ? error.getClass().getSimpleName() : error.getMessage();
            InfinityWhat.LOGGER.warning("Loot Studio command failed: " + message);
            reply(sender, "[infwhat] loot error: " + message);
        }
    }

    private static int parseInt(String raw, String label, int min, int max) {
        int value;
        try {
            value = Integer.parseInt(raw);
        } catch (NumberFormatException error) {
            throw new IllegalArgumentException(label + " must be an integer");
        }
        if (value < min || value > max) {
            throw new IllegalArgumentException(label + " must be between " + min + " and " + max);
        }
        return value;
    }

    private static void reply(ICommandSender sender, String text) {
        sender.sendChatToPlayer(ChatMessageComponent.createFromText(text));
    }

    /** 1.6.4's CommandBase does not implement Comparable; the registry sorts commands by name. */
    @Override
    public int compareTo(Object other) {
        return getCommandName().compareTo(((net.minecraft.command.ICommand) other).getCommandName());
    }

    @Override
    public List addTabCompletionOptions(ICommandSender sender, String[] args) {
        if (args.length == 1) {
            return getListOfStringsMatchingLastWord(args, "stats", "inspect", "forceoff",
                    "reload", "loot");
        }
        if (args.length == 2 && "loot".equals(args[0])) {
            return getListOfStringsMatchingLastWord(args, "list", "export", "import", "set",
                    "clear", "reset", "reload");
        }
        if (args.length == 3 && "loot".equals(args[0])
                && !"list".equals(args[1]) && !"reload".equals(args[1])) {
            return getListOfStringsMatchingLastWord(args,
                    LootStudioService.listEntities().toArray(new String[0]));
        }
        return null;
    }
}
