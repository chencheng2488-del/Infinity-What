package com.bandybus.infwhat.command;

import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorTileEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorTileEntity;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.loot.LootStudioCommand;
import com.bandybus.infwhat.util.Chat;
import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.BlockPos;
import net.minecraft.world.World;

/** Shared implementation of the {@code /infwhat} sub-commands. */
public final class InfWhatActions {

    private InfWhatActions() {
    }

    public static int stats(ICommandSender sender) {
        String text = "[infwhat] governance="
                + (ServerGovernance.requireOp() ? "op-only" : "everyone")
                + " forceOff=" + ServerGovernance.isForceOff()
                + " dedicatedInfinite=" + ServerGovernance.dedicatedServerInfinite()
                + " dimensions={blacklist=" + ServerGovernance.dimensionBlacklist()
                + ", whitelist=" + ServerGovernance.dimensionWhitelist() + '}';
        Chat.send(sender, text);
        return 1;
    }

    public static int inspect(MinecraftServer server, ICommandSender sender, String[] args, int offset) {
        if (args.length < offset + 3) {
            Chat.send(sender, "[infwhat] usage: /infwhat inspect <x> <y> <z>");
            return 0;
        }
        BlockPos pos;
        try {
            pos = CommandBase.parseBlockPos(sender, args, offset, false);
        } catch (CommandException error) {
            Chat.send(sender, "[infwhat] invalid coordinates");
            return 0;
        }
        World world = sender.getEntityWorld();
        if (world == null) {
            Chat.send(sender, "[infwhat] sender has no world");
            return 0;
        }
        TileEntity tileEntity = world.getTileEntity(pos);
        if (tileEntity == null) {
            Chat.send(sender, "[infwhat] no block entity at " + pos);
            return 0;
        }
        String detail;
        if (tileEntity instanceof InfItemGeneratorTileEntity) {
            InfItemGeneratorTileEntity item = (InfItemGeneratorTileEntity) tileEntity;
            detail = "item infinite=" + item.isInfinite() + " rate=" + item.getTotalEffectiveRate();
        } else if (tileEntity instanceof InfFluidGeneratorTileEntity) {
            InfFluidGeneratorTileEntity fluid = (InfFluidGeneratorTileEntity) tileEntity;
            detail = "fluid infinite=" + fluid.isInfinite() + " rateMb="
                    + fluid.getTotalEffectiveRateMb();
        } else {
            Chat.send(sender, "[infwhat] not an Infinity What generator: " + pos);
            return 0;
        }
        Chat.send(sender, "[infwhat] " + world.provider.getDimensionId() + " " + pos + " " + detail
                + " dimensionAllowed=" + ServerGovernance.isDimensionAllowed(world));
        return 1;
    }

    public static int forceOff(MinecraftServer server, ICommandSender sender) {
        boolean state = ServerGovernance.toggleForceOff();
        AuditLog.write(server, sender.getCommandSenderName(), "forceoff", "state=" + state);
        Chat.send(sender, "[infwhat] forceOff=" + state);
        return 1;
    }

    public static int reload(MinecraftServer server, ICommandSender sender) {
        boolean ok = ServerGovernance.reload(server);
        AuditLog.write(server, sender.getCommandSenderName(), "reload", "ok=" + ok);
        Chat.send(sender, "[infwhat] reload " + (ok ? "ok" : "failed"));
        return ok ? 1 : 0;
    }

    public static int loot(MinecraftServer server, ICommandSender sender, String[] args, int offset) {
        return LootStudioCommand.handle(server, sender, args, offset);
    }
}
