package com.bandybus.infwhat.command;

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
import net.minecraft.class_1657;
import net.minecraft.class_1661;
import net.minecraft.class_1703;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2186;
import net.minecraft.class_2262;
import net.minecraft.class_2338;
import net.minecraft.class_2540;
import net.minecraft.class_2561;
import net.minecraft.class_2585;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_3218;
import net.minecraft.class_3222;
import net.minecraft.server.MinecraftServer;
import java.util.List;

/** `/infwhat` administrative commands. Permission level 2 (OP). */
public final class InfWhatCommand {

    private InfWhatCommand() {
    }

    /** Fabric: registered from {@code CommandRegistrationCallback} in {@code GovernanceEvents}. */
    public static void register(CommandDispatcher<class_2168> dispatcher) {
        dispatcher.register(class_2170.method_9247("infwhat")
                .requires(source -> source.method_9259(2))
                .then(class_2170.method_9247("stats").executes(InfWhatCommand::stats))
                .then(class_2170.method_9247("inspect")
                        .then(class_2170.method_9244("pos", class_2262.method_9698())
                                .executes(InfWhatCommand::inspect)))
                .then(class_2170.method_9247("transport")
                        .then(class_2170.method_9247("scan")
                                .then(class_2170.method_9244("pos", class_2262.method_9698())
                                        .executes(InfWhatCommand::transportScan)))
                        .then(class_2170.method_9247("info")
                                .then(class_2170.method_9244("pos", class_2262.method_9698())
                                        .executes(InfWhatCommand::transportInfo)))
                        .then(class_2170.method_9247("link")
                                .then(class_2170.method_9244("first", class_2262.method_9698())
                                        .then(class_2170.method_9244("second", class_2262.method_9698())
                                                .executes(InfWhatCommand::transportLink))))
                        .then(class_2170.method_9247("unlink")
                                .then(class_2170.method_9244("pos", class_2262.method_9698())
                                        .executes(InfWhatCommand::transportUnlink)))
                        .then(class_2170.method_9247("reverse")
                                .then(class_2170.method_9244("pos", class_2262.method_9698())
                                        .executes(InfWhatCommand::transportReverse)))
                        .then(class_2170.method_9247("state")
                                .then(class_2170.method_9244("node", class_2262.method_9698())
                                        .then(class_2170.method_9244("block", class_2262.method_9698())
                                                .then(class_2170.method_9247("neutral")
                                                        .executes(ctx -> transportState(ctx, NodeState.NEUTRAL)))
                                                .then(class_2170.method_9247("input")
                                                        .executes(ctx -> transportState(ctx, NodeState.INPUT)))
                                                .then(class_2170.method_9247("output")
                                                        .executes(ctx -> transportState(ctx, NodeState.OUTPUT)))
                                                .then(class_2170.method_9247("mixed")
                                                        .executes(ctx -> transportState(ctx, NodeState.MIXED)))))))
                        .then(class_2170.method_9247("open")
                                .then(class_2170.method_9244("player", class_2186.method_9305())
                                        .then(class_2170.method_9244("pos", class_2262.method_9698())
                                                .executes(InfWhatCommand::transportOpen))))
                .then(class_2170.method_9247("forceoff").executes(InfWhatCommand::forceOff))
                .then(class_2170.method_9247("reload").executes(InfWhatCommand::reload))
                .then(LootStudioCommand.build()));
    }

    private static int stats(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        MinecraftServer server = source.method_9211();
        StringBuilder builder = new StringBuilder("[infwhat] governance=")
                .append(ServerGovernance.requireOp() ? "op-only" : "everyone")
                .append(" forceOff=").append(ServerGovernance.isForceOff())
                .append(" dedicatedInfinite=").append(ServerGovernance.dedicatedServerInfinite())
                .append(" itemMachines=").append(InfItemGeneratorBlockEntity.loadedCount())
                .append(" fluidMachines=").append(InfFluidGeneratorBlockEntity.loadedCount())
                .append(" dimensions={blacklist=").append(ServerGovernance.dimensionBlacklist())
                .append(", whitelist=").append(ServerGovernance.dimensionWhitelist()).append('}');
        source.method_9226(new class_2585(builder.toString()), false);
        return 1;
    }

    private static int inspect(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 pos = class_2262.method_9696(context, "pos");
        class_3218 level = source.method_9225();
        class_2586 blockEntity = level.method_8321(pos);
        if (blockEntity == null) {
            source.method_9213(new class_2585("[infwhat] no block entity at " + pos));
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
            source.method_9213(new class_2585("[infwhat] not an Infinity What generator: " + pos));
            return 0;
        }
        String result = "[infwhat] " + level.method_27983().method_29177() + " " + pos + " " + detail
                + " dimensionAllowed=" + ServerGovernance.isDimensionAllowed(level);
        source.method_9226(new class_2585(result), false);
        return 1;
    }

    private static int transportScan(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 pos = class_2262.method_9696(context, "pos");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(pos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(pos);
        int before = node.states().size();
        node.scanContainers(level);
        source.method_9226(new class_2585("[infwhat] transport scan " + pos
                + " before=" + before + " after=" + node.states().size()
                + " radius=" + node.radius()), false);
        return 1;
    }

    private static int transportInfo(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 pos = class_2262.method_9696(context, "pos");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(pos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(pos);
        String states = node.states().entrySet().stream()
                .limit(8)
                .<String>map(entry -> entry.getKey().method_23854() + "=" + entry.getValue())
                .reduce((a, b) -> a + ", " + b)
                .orElse("-");
        String result = "[infwhat] transport " + pos
                + " linked=" + node.isLinked()
                + " link=" + (node.linkPos() == null ? "-" : node.linkPos().method_23854())
                + " states=" + node.states().size()
                + " [" + states + "]";
        source.method_9226(new class_2585(result), false);
        return 1;
    }

    private static int transportLink(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 firstPos = class_2262.method_9696(context, "first");
        class_2338 secondPos = class_2262.method_9696(context, "second");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(firstPos) instanceof TransportNodeBlockEntity)
                || !(level.method_8321(secondPos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] both positions must be transport nodes"));
            return 0;
        }
        TransportNodeBlockEntity first = (TransportNodeBlockEntity) level.method_8321(firstPos);
        TransportNodeBlockEntity second = (TransportNodeBlockEntity) level.method_8321(secondPos);
        first.scanContainers(level);
        second.scanContainers(level);
        if (!first.linkTo(level, secondPos)) {
            source.method_9213(new class_2585("[infwhat] link failed (already linked or invalid)"));
            return 0;
        }
        first.autoAssignIfBlocked(second);
        source.method_9226(new class_2585("[infwhat] linked " + firstPos.method_23854()
                + " <-> " + secondPos.method_23854()
                + " firstStates=" + first.states().size()
                + " secondStates=" + second.states().size()), false);
        return 1;
    }

    private static int transportUnlink(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 pos = class_2262.method_9696(context, "pos");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(pos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(pos);
        node.unlink();
        source.method_9226(new class_2585("[infwhat] unlinked " + pos.method_23854()), false);
        return 1;
    }

    private static int transportReverse(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 pos = class_2262.method_9696(context, "pos");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(pos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] not a transport node at " + pos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(pos);
        node.reverseAll();
        source.method_9226(new class_2585("[infwhat] reversed states at " + pos.method_23854()), false);
        return 1;
    }

    private static int transportState(CommandContext<class_2168> context, NodeState state)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        class_2338 nodePos = class_2262.method_9696(context, "node");
        class_2338 blockPos = class_2262.method_9696(context, "block");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(nodePos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] not a transport node at " + nodePos));
            return 0;
        }
        TransportNodeBlockEntity node = (TransportNodeBlockEntity) level.method_8321(nodePos);
        if (!node.states().containsKey(blockPos)) {
            source.method_9213(new class_2585("[infwhat] block is not connected to this node: " + blockPos));
            return 0;
        }
        node.setState(blockPos, state);
        source.method_9226(new class_2585("[infwhat] " + blockPos.method_23854()
                + " -> " + state.name()), false);
        return 1;
    }

    private static int transportOpen(CommandContext<class_2168> context)  throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        class_2168 source = context.getSource();
        final class_2338 pos = class_2262.method_9696(context, "pos");
        class_3218 level = source.method_9225();
        if (!(level.method_8321(pos) instanceof TransportNodeBlockEntity)) {
            source.method_9213(new class_2585("[infwhat] not a transport node at " + pos));
            return 0;
        }
        class_3222 target;
        try {
            target = class_2186.method_9315(context, "player");
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException exception) {
            source.method_9213(new class_2585("[infwhat] player not found"));
            return 0;
        }
        // Fabric replacement for NetworkHooks.openScreen(provider, pos): the factory writes the
        // target position into the open-screen payload itself.
        target.method_17355(new ExtendedScreenHandlerFactory() {
            @Override
            public class_2561 method_5476() {
                return new class_2588("screen.infwhat.transport_node");
            }

            @Override
            public class_1703 createMenu(int id, class_1661 inventory, class_1657 player) {
                return new com.bandybus.infwhat.menu.TransportNodeMenu(id, inventory, pos);
            }

            @Override
            public void writeScreenOpeningData(class_3222 player, class_2540 buffer) {
                buffer.method_10807(pos);
            }
        });
        source.method_9226(new class_2585("[infwhat] opened transport node GUI for "
                + target.method_7334().getName() + " at " + pos.method_23854()), false);
        return 1;
    }

    private static int reload(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        boolean ok = ServerGovernance.reload(source.method_9211());
        if (ok) {
            RecipeGovernance.apply(source.method_9211());
        }
        AuditLog.write(source.method_9211(), source.method_9214(), "reload", "ok=" + ok);
        source.method_9226(new class_2585("[infwhat] reload " + (ok ? "ok" : "failed")), true);
        return ok ? 1 : 0;
    }

    private static int forceOff(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        boolean state = ServerGovernance.toggleForceOff();
        String actor = source.method_9214();
        AuditLog.write(source.method_9211(), actor, "forceoff", "state=" + state);
        source.method_9226(new class_2585("[infwhat] forceOff=" + state), true);
        return 1;
    }
}
