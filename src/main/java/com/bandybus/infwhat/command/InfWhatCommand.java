package com.bandybus.infwhat.command;

import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.governance.RecipeGovernance;
import com.bandybus.infwhat.loot.LootStudioCommand;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;

import java.util.List;

/** `/infwhat` administrative commands. Permission level 2 (OP). */
public final class InfWhatCommand {

    private InfWhatCommand() {
    }

    public static void register(net.minecraftforge.event.RegisterCommandsEvent event) {
        CommandDispatcher<CommandSourceStack> dispatcher = event.getDispatcher();
        dispatcher.register(Commands.literal("infwhat")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("stats").executes(InfWhatCommand::stats))
                .then(Commands.literal("inspect")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(InfWhatCommand::inspect)))
                .then(Commands.literal("forceoff").executes(InfWhatCommand::forceOff))
                .then(Commands.literal("reload").executes(InfWhatCommand::reload))
                .then(LootStudioCommand.build()));
    }

    private static int stats(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        MinecraftServer server = source.getServer();
        StringBuilder builder = new StringBuilder("[infwhat] governance=")
                .append(ServerGovernance.requireOp() ? "op-only" : "everyone")
                .append(" forceOff=").append(ServerGovernance.isForceOff())
                .append(" dedicatedInfinite=").append(ServerGovernance.dedicatedServerInfinite())
                .append(" itemMachines=").append(InfItemGeneratorBlockEntity.loadedCount())
                .append(" fluidMachines=").append(InfFluidGeneratorBlockEntity.loadedCount())
                .append(" dimensions={blacklist=").append(ServerGovernance.dimensionBlacklist())
                .append(", whitelist=").append(ServerGovernance.dimensionWhitelist()).append('}');
        source.sendSuccess(() -> Component.literal(builder.toString()), false);
        return 1;
    }

    private static int inspect(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        var blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            source.sendFailure(Component.literal("[infwhat] no block entity at " + pos));
            return 0;
        }
        String detail;
        if (blockEntity instanceof InfItemGeneratorBlockEntity item) {
            detail = "item infinite=" + item.isInfinite() + " rate=" + item.getTotalEffectiveRate();
        } else if (blockEntity instanceof InfFluidGeneratorBlockEntity fluid) {
            detail = "fluid infinite=" + fluid.isInfinite() + " rateMb=" + fluid.getTotalEffectiveRateMb();
        } else {
            source.sendFailure(Component.literal("[infwhat] not an Infinity What generator: " + pos));
            return 0;
        }
        String result = "[infwhat] " + level.dimension().location() + " " + pos + " " + detail
                + " dimensionAllowed=" + ServerGovernance.isDimensionAllowed(level);
        source.sendSuccess(() -> Component.literal(result), false);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean ok = ServerGovernance.reload(source.getServer());
        if (ok) {
            RecipeGovernance.apply(source.getServer());
        }
        AuditLog.write(source.getServer(), source.getTextName(), "reload", "ok=" + ok);
        source.sendSuccess(() -> Component.literal("[infwhat] reload " + (ok ? "ok" : "failed")), true);
        return ok ? 1 : 0;
    }

    private static int forceOff(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean state = ServerGovernance.toggleForceOff();
        String actor = source.getTextName();
        AuditLog.write(source.getServer(), actor, "forceoff", "state=" + state);
        source.sendSuccess(() -> Component.literal("[infwhat] forceOff=" + state), true);
        return 1;
    }
}
