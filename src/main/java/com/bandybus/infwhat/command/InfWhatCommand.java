package com.bandybus.infwhat.command;

import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.network.chat.TextComponent;
import com.bandybus.infwhat.audit.AuditLog;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.governance.RecipeGovernance;
import com.bandybus.infwhat.loot.LootStudioCommand;
import com.bandybus.infwhat.governance.ServerGovernance;
import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import com.bandybus.infwhat.transport.NodeState;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.fabric.api.screenhandler.v1.ExtendedScreenHandlerFactory;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.List;

/** `/infwhat` administrative commands. Permission level 2 (OP). */
public final class InfWhatCommand {

    private InfWhatCommand() {
    }

    /** Fabric: registered from {@code CommandRegistrationCallback} in {@code GovernanceEvents}. */
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("infwhat")
                .requires(source -> source.hasPermission(2))
                .then(Commands.literal("stats").executes(InfWhatCommand::stats))
                .then(Commands.literal("inspect")
                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                .executes(InfWhatCommand::inspect)))
                .then(Commands.literal("transport")
                        .then(Commands.literal("scan")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(InfWhatCommand::transportScan)))
                        .then(Commands.literal("info")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(InfWhatCommand::transportInfo)))
                        .then(Commands.literal("link")
                                .then(Commands.argument("first", BlockPosArgument.blockPos())
                                        .then(Commands.argument("second", BlockPosArgument.blockPos())
                                                .executes(InfWhatCommand::transportLink))))
                        .then(Commands.literal("unlink")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(InfWhatCommand::transportUnlink)))
                        .then(Commands.literal("reverse")
                                .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                        .executes(InfWhatCommand::transportReverse)))
                        .then(Commands.literal("state")
                                .then(Commands.argument("node", BlockPosArgument.blockPos())
                                        .then(Commands.argument("block", BlockPosArgument.blockPos())
                                                .then(Commands.literal("neutral")
                                                        .executes(ctx -> transportState(ctx, NodeState.NEUTRAL)))
                                                .then(Commands.literal("input")
                                                        .executes(ctx -> transportState(ctx, NodeState.INPUT)))
                                                .then(Commands.literal("output")
                                                        .executes(ctx -> transportState(ctx, NodeState.OUTPUT)))
                                                .then(Commands.literal("mixed")
                                                        .executes(ctx -> transportState(ctx, NodeState.MIXED)))))))
                        .then(Commands.literal("open")
                                .then(Commands.argument("player", EntityArgument.player())
                                        .then(Commands.argument("pos", BlockPosArgument.blockPos())
                                                .executes(InfWhatCommand::transportOpen))))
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
        source.sendSuccess(new TextComponent(builder.toString()), false);
        return 1;
    }

    private static int inspect(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (blockEntity == null) {
            source.sendFailure(new TextComponent("[infwhat] no block entity at " + pos));
            return 0;
        }
        String detail;
        if (blockEntity instanceof InfItemGeneratorBlockEntity) {
            InfItemGeneratorBlockEntity item = (InfItemGeneratorBlockEntity) blockEntity;
            detail = "item infinite=" + item.isInfinite() + " rate=" + item.getTotalEffectiveRate();
        } else if (blockEntity instanceof InfFluidGeneratorBlockEntity) {
            InfFluidGeneratorBlockEntity fluid = (InfFluidGeneratorBlockEntity) blockEntity;
            detail = "fluid infinite=" + fluid.isInfinite() + " rateMb=" + fluid.getTotalEffectiveRateMb();
        } else {
            source.sendFailure(new TextComponent("[infwhat] not an Infinity What generator: " + pos));
            return 0;
        }
        String result = "[infwhat] " + level.dimension().location() + " " + pos + " " + detail
                + " dimensionAllowed=" + ServerGovernance.isDimensionAllowed(level);
        source.sendSuccess(new TextComponent(result), false);
        return 1;
    }

    private static int transportScan(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(pos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(pos);
        int before = node.states().size();
        node.scanContainers(level);
        source.sendSuccess(new TextComponent("[infwhat] transport scan " + pos
                + " before=" + before + " after=" + node.states().size()
                + " radius=" + node.radius()), false);
        return 1;
    }

    private static int transportInfo(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(pos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(pos);
        String states = node.states().entrySet().stream()
                .limit(8)
                .<String>map(entry -> entry.getKey().toShortString() + "=" + entry.getValue())
                .reduce((a, b) -> a + ", " + b)
                .orElse("-");
        String result = "[infwhat] transport " + pos
                + " linked=" + node.isLinked()
                + " link=" + (node.linkPos() == null ? "-" : node.linkPos().toShortString())
                + " states=" + node.states().size()
                + " [" + states + "]";
        source.sendSuccess(new TextComponent(result), false);
        return 1;
    }

    private static int transportLink(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos firstPos = BlockPosArgument.getLoadedBlockPos(context, "first");
        BlockPos secondPos = BlockPosArgument.getLoadedBlockPos(context, "second");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(firstPos) instanceof TransportNodeBlockEntity)
                || !(level.getBlockEntity(secondPos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] both positions must be transport nodes"));
            return 0;
        }
        TransportNodeBlockEntity first = (TransportNodeBlockEntity) level.getBlockEntity(firstPos);
        TransportNodeBlockEntity second = (TransportNodeBlockEntity) level.getBlockEntity(secondPos);
        first.scanContainers(level);
        second.scanContainers(level);
        if (!first.linkTo(level, secondPos)) {
            source.sendFailure(new TextComponent("[infwhat] link failed (already linked or invalid)"));
            return 0;
        }
        first.autoAssignIfBlocked(second);
        source.sendSuccess(new TextComponent("[infwhat] linked " + firstPos.toShortString()
                + " <-> " + secondPos.toShortString()
                + " firstStates=" + first.states().size()
                + " secondStates=" + second.states().size()), false);
        return 1;
    }

    private static int transportUnlink(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(pos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(pos);
        node.unlink();
        source.sendSuccess(new TextComponent("[infwhat] unlinked " + pos.toShortString()), false);
        return 1;
    }

    private static int transportReverse(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(pos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(pos);
        node.reverseAll();
        source.sendSuccess(new TextComponent("[infwhat] reversed states at " + pos.toShortString()), false);
        return 1;
    }

    private static int transportState(CommandContext<CommandSourceStack> context, NodeState state)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        BlockPos nodePos = BlockPosArgument.getLoadedBlockPos(context, "node");
        BlockPos blockPos = BlockPosArgument.getLoadedBlockPos(context, "block");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(nodePos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] not a transport node at " + nodePos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.getBlockEntity(nodePos);
        if (!node.states().containsKey(blockPos)) {
            source.sendFailure(new TextComponent("[infwhat] block is not connected to this node: " + blockPos));
            return 0;
        }
        node.setState(blockPos, state);
        source.sendSuccess(new TextComponent("[infwhat] " + blockPos.toShortString()
                + " -> " + state.name()), false);
        return 1;
    }

    private static int transportOpen(CommandContext<CommandSourceStack> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        final BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "pos");
        ServerLevel level = source.getLevel();
        if (!(level.getBlockEntity(pos) instanceof TransportNodeBlockEntity)) {
            source.sendFailure(new TextComponent("[infwhat] not a transport node at " + pos));
            return 0;
        }
        ServerPlayer target;
        try {
            target = EntityArgument.getPlayer(context, "player");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
            source.sendFailure(new TextComponent("[infwhat] player not found"));
            return 0;
        }
        // Fabric replacement for NetworkHooks.openScreen(provider, pos): the factory writes the
        // target position into the open-screen payload itself.
        target.openMenu(new ExtendedScreenHandlerFactory() {
            @Override
            public Component getDisplayName() {
                return new TranslatableComponent("screen.infwhat.transport_node");
            }

            @Override
            public AbstractContainerMenu createMenu(int id, Inventory inventory, Player player) {
                return new com.bandybus.infwhat.menu.TransportNodeMenu(id, inventory, pos);
            }

            @Override
            public void writeScreenOpeningData(ServerPlayer player, FriendlyByteBuf buffer) {
                buffer.writeBlockPos(pos);
            }
        });
        source.sendSuccess(new TextComponent("[infwhat] opened transport node GUI for "
                + target.getGameProfile().getName() + " at " + pos.toShortString()), false);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean ok = ServerGovernance.reload(source.getServer());
        if (ok) {
            RecipeGovernance.apply(source.getServer());
        }
        AuditLog.write(source.getServer(), source.getTextName(), "reload", "ok=" + ok);
        source.sendSuccess(new TextComponent("[infwhat] reload " + (ok ? "ok" : "failed")), true);
        return ok ? 1 : 0;
    }

    private static int forceOff(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        boolean state = ServerGovernance.toggleForceOff();
        String actor = source.getTextName();
        AuditLog.write(source.getServer(), actor, "forceoff", "state=" + state);
        source.sendSuccess(new TextComponent("[infwhat] forceOff=" + state), true);
        return 1;
    }
}
