package com.bandybus.infwhat.command;

import net.minecraft.command.CommandBase;
import net.minecraft.command.CommandException;
import net.minecraft.command.ICommandSender;
import net.minecraft.server.MinecraftServer;

/** {@code /infwhat} administrative commands (permission level 2), 1.8 command API. */
public class InfWhatCommand extends CommandBase {

    @Override
    public String getCommandName() {
        return "infwhat";
    }

    @Override
    public String getCommandUsage(ICommandSender sender) {
        return "commands.infwhat.usage";
    }

    @Override
    public int getRequiredPermissionLevel() {
        return 2;
    }

    @Override
    public void processCommand(ICommandSender sender, String[] args) throws CommandException {
        MinecraftServer server = MinecraftServer.getServer();
        if (args.length == 0) {
            throw new CommandException("commands.infwhat.usage");
        }
        if ("stats".equalsIgnoreCase(args[0])) {
            InfWhatActions.stats(sender);
            return;
        }
        if ("inspect".equalsIgnoreCase(args[0])) {
            InfWhatActions.inspect(server, sender, args, 1);
            return;
        }
        if ("forceoff".equalsIgnoreCase(args[0])) {
            InfWhatActions.forceOff(server, sender);
            return;
        }
        if ("reload".equalsIgnoreCase(args[0])) {
            InfWhatActions.reload(server, sender);
            return;
        }
        if ("loot".equalsIgnoreCase(args[0])) {
            InfWhatActions.loot(server, sender, args, 1);
            return;
        }
        throw new CommandException("commands.infwhat.usage");
    }
}
