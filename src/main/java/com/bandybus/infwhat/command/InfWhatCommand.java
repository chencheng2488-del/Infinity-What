package com.bandybus.infwhat.command;

import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.arguments.BlockPosArgument;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.StringTextComponent;
import net.minecraft.world.server.ServerWorld;

/** `/infwhat` administrative commands. Permission level 2 (OP). */
public final class InfWhatCommand {

    private InfWhatCommand() {
    }

    public static void register(net.minecraftforge.fml.event.server.FMLServerStartingEvent event) {
        CommandDispatcher<CommandSource> dispatcher = event.getCommandDispatcher();
        dispatcher.register(Commands.literal("infwhat")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("stats").executes(InfWhatCommand::stats))
                .then(Commands.literal("inspect")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(InfWhatCommand::inspect)))
                .then(Commands.literal("forceoff").executes(InfWhatCommand::forceOff))
                .then(Commands.literal("reload").executes(InfWhatCommand::reload))
                .then(com.bandybus.infwhat.loot.LootStudioCommand.build()));
    }

    private static int stats(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        String text = "[infwhat] governance="
                + (ServerGovernance.requireOp() ? "op-only" : "everyone")
                + " forceOff=" + ServerGovernance.isForceOff()
                + " dedicatedInfinite=" + ServerGovernance.dedicatedServerInfinite()
                + " dimensions={blacklist=" + ServerGovernance.dimensionBlacklist()
                + ", whitelist=" + ServerGovernance.dimensionWhitelist() + '}';
        source.sendSuccess(new StringTextComponent(text), false);
        return 1;
    }

    private static int inspect(CommandContext<CommandSource> context) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSource source = context.getSource();
        BlockPos pos = BlockPosArgument.getOrLoadBlockPos(context, "pos");
        ServerWorld world = source.getLevel();
        TileEntity tileEntity = world.getBlockEntity(pos);
        if (tileEntity == null) {
            source.sendFailure(new StringTextComponent("[infwhat] no block entity at " + pos));
            return 0;
        }
        String detail;
        if (tileEntity instanceof InfItemGeneratorBlockEntity) {
            InfItemGeneratorBlockEntity item = (InfItemGeneratorBlockEntity) tileEntity;
            detail = "item infinite=" + item.isInfinite() + " rate=" + item.getTotalEffectiveRate();
        } else if (tileEntity instanceof InfFluidGeneratorBlockEntity) {
            InfFluidGeneratorBlockEntity fluid = (InfFluidGeneratorBlockEntity) tileEntity;
            detail = "fluid infinite=" + fluid.isInfinite() + " rateMb=" + fluid.getTotalEffectiveRateMb();
        } else {
            source.sendFailure(new StringTextComponent("[infwhat] not an Infinity What generator: " + pos));
            return 0;
        }
        String result = "[infwhat] " + com.bandybus.infwhat.util.Compat.dimensionId(world) + " " + pos + " " + detail
                + " dimensionAllowed=" + ServerGovernance.isDimensionAllowed(world);
        source.sendSuccess(new StringTextComponent(result), false);
        return 1;
    }

    private static int reload(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        boolean ok = ServerGovernance.reload(source.getServer());
        AuditLog.write(source.getServer(), source.getTextName(), "reload", "ok=" + ok);
        source.sendSuccess(new StringTextComponent("[infwhat] reload " + (ok ? "ok" : "failed")), true);
        return ok ? 1 : 0;
    }

    private static int forceOff(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        boolean state = ServerGovernance.toggleForceOff();
        AuditLog.write(source.getServer(), source.getTextName(), "forceoff", "state=" + state);
        source.sendSuccess(new StringTextComponent("[infwhat] forceOff=" + state), true);
        return 1;
    }
}
