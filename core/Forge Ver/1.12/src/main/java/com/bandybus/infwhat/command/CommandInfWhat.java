package com.bandybus.infwhat.command;

import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorTileEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorTileEntity;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.integration.thaumcraft6.ThaumcraftCommandIntegration;
import com.bandybus.infwhat.loot.LootStudioCommand;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.util.text.TextComponentTranslation;
import net.minecraft.world.World;
import net.minecraftforge.fml.common.Loader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * The {@code /infwhat} command: server governance and Loot Studio, plus the existing Thaumcraft 6
 * cheat action that unlocks all research and all aspect discoveries at once.
 */
public class CommandInfWhat extends CommandBase {

    private static final String THAUMCRAFT_MODID = "thaumcraft";
    private static final String ALL_COLLECT = "thaumcraftallcollect";
    private static final List<String> ROOT_SUBCOMMANDS = Arrays.asList(
            "stats", "inspect", "forceoff", "reload", "loot", ALL_COLLECT);

    @Override
    public String getName() {
        return "infwhat";
    }

    @Override
    public String getUsage(ICommandSender sender) {
        return "/infwhat stats | inspect <x> <y> <z> | forceoff | reload | loot <...> | "
                + "thaumcraftallcollect [player]";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void execute(MinecraftServer server, ICommandSender sender, String[] args)
            throws CommandException {
        if (args.length >= 1 && ALL_COLLECT.equalsIgnoreCase(args[0])) {
            if (!Loader.isModLoaded(THAUMCRAFT_MODID)) {
                throw new CommandException(
                        "command.infwhat.thaumcraftallcollect.not_loaded");
            }
            EntityPlayerMP target = resolveTarget(server, sender, args);
            ThaumcraftCommandIntegration.collectEverything(server, target);
            sender.sendMessage(new TextComponentTranslation(
                    "command.infwhat.thaumcraftallcollect.success", target.getName()));
            return;
        }
        if (args.length == 0) {
            throw new CommandException("command.infwhat.usage");
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        if ("stats".equals(sub)) {
            stats(sender);
        } else if ("inspect".equals(sub)) {
            inspect(sender, args);
        } else if ("forceoff".equals(sub)) {
            forceOff(server, sender);
        } else if ("reload".equals(sub)) {
            reload(server, sender);
        } else if ("loot".equals(sub)) {
            LootStudioCommand.execute(server, sender, Arrays.copyOfRange(args, 1, args.length));
        } else {
            throw new CommandException("command.infwhat.usage");
        }
    }

    private static void stats(ICommandSender sender) {
        String text = "[infwhat] governance="
                + (ServerGovernance.requireOp() ? "op-only" : "everyone")
                + " forceOff=" + ServerGovernance.isForceOff()
                + " dedicatedInfinite=" + ServerGovernance.dedicatedServerInfinite()
                + " dimensions={blacklist=" + ServerGovernance.dimensionBlacklist()
                + ", whitelist=" + ServerGovernance.dimensionWhitelist() + '}';
        sender.sendMessage(new TextComponentString(text));
    }

    private static void inspect(ICommandSender sender, String[] args) throws CommandException {
        if (args.length != 4) {
            throw new CommandException("usage: /infwhat inspect <x> <y> <z>");
        }
        int x = CommandBase.parseInt(args[1], -30000000, 30000000);
        int y = CommandBase.parseInt(args[2], 0, 255);
        int z = CommandBase.parseInt(args[3], -30000000, 30000000);
        World world = sender.getEntityWorld();
        BlockPos pos = new BlockPos(x, y, z);
        TileEntity tileEntity = world.getTileEntity(pos);
        if (tileEntity == null) {
            sender.sendMessage(new TextComponentString("[infwhat] no block entity at " + pos));
            return;
        }
        String detail;
        if (tileEntity instanceof InfItemGeneratorTileEntity) {
            InfItemGeneratorTileEntity item = (InfItemGeneratorTileEntity) tileEntity;
            detail = "item infinite=" + item.isInfinite() + " rate=" + item.getTotalEffectiveRate();
        } else if (tileEntity instanceof InfFluidGeneratorTileEntity) {
            InfFluidGeneratorTileEntity fluid = (InfFluidGeneratorTileEntity) tileEntity;
            detail = "fluid infinite=" + fluid.isInfinite() + " rateMb=" + fluid.getTotalEffectiveRateMb();
        } else {
            sender.sendMessage(new TextComponentString(
                    "[infwhat] not an Infinity What generator: " + pos));
            return;
        }
        String result = "[infwhat] " + dimensionLabel(world) + " " + pos + " " + detail
                + " dimensionAllowed=" + ServerGovernance.isDimensionAllowed(world);
        sender.sendMessage(new TextComponentString(result));
    }

    private static String dimensionLabel(World world) {
        int id = world.provider.getDimension();
        if (id == 0) {
            return "minecraft:overworld";
        }
        if (id == -1) {
            return "minecraft:the_nether";
        }
        if (id == 1) {
            return "minecraft:the_end";
        }
        return Integer.toString(id);
    }

    private static void forceOff(MinecraftServer server, ICommandSender sender) {
        boolean state = ServerGovernance.toggleForceOff();
        AuditLog.write(server, sender.getName(), "forceoff", "state=" + state);
        sender.sendMessage(new TextComponentString("[infwhat] forceOff=" + state));
    }

    private static void reload(MinecraftServer server, ICommandSender sender) throws CommandException {
        boolean ok = ServerGovernance.reload(server);
        AuditLog.write(server, sender.getName(), "reload", "ok=" + ok);
        sender.sendMessage(new TextComponentString("[infwhat] reload " + (ok ? "ok" : "failed")));
        if (!ok) {
            throw new CommandException("governance config reload failed (config/infwhat.cfg missing?)");
        }
    }

    private static EntityPlayerMP resolveTarget(MinecraftServer server, ICommandSender sender,
                                                String[] args) throws CommandException {
        if (args.length >= 2) {
            return getPlayer(server, sender, args[1]);
        }
        if (sender instanceof EntityPlayerMP) {
            return (EntityPlayerMP) sender;
        }
        throw new CommandException("command.infwhat.thaumcraftallcollect.no_player");
    }

    @Override
    public List<String> getTabCompletions(MinecraftServer server, ICommandSender sender,
                                          String[] args, BlockPos targetPos) {
        if (args.length == 0) {
            return new ArrayList<String>(ROOT_SUBCOMMANDS);
        }
        if (args.length == 1) {
            List<String> result = new ArrayList<String>();
            for (String value : ROOT_SUBCOMMANDS) {
                if (value.startsWith(args[0])) {
                    result.add(value);
                }
            }
            return result;
        }
        if ("loot".equalsIgnoreCase(args[0])) {
            return LootStudioCommand.getTabCompletions(server, sender,
                    Arrays.copyOfRange(args, 1, args.length));
        }
        if (ALL_COLLECT.equalsIgnoreCase(args[0]) && args.length == 2) {
            return getListOfStringsMatchingLastWord(args, server.getOnlinePlayerNames());
        }
        return new ArrayList<String>();
    }

    @Override
    public boolean isUsernameIndex(String[] args, int index) {
        return args.length >= 1 && ALL_COLLECT.equalsIgnoreCase(args[0]) && index == 1;
    }

    @Override
    public List<String> getAliases() {
        return new ArrayList<String>();
    }
}
