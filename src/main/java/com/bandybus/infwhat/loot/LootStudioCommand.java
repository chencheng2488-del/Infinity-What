package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;

import java.util.List;

/** `/infwhat loot ...` command tree for the Phase 1 Loot Studio. */
public final class LootStudioCommand {

    private LootStudioCommand() {
    }

    public static LiteralArgumentBuilder<CommandSourceStack> build() {
        return Commands.literal("loot")
                .then(Commands.literal("list").executes(LootStudioCommand::list))
                .then(Commands.literal("export")
                        .then(Commands.argument("entity", ResourceLocationArgument.id())
                                .executes(context -> export(context, false))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> export(context, true)))))
                .then(Commands.literal("import")
                        .then(Commands.argument("entity", ResourceLocationArgument.id())
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(LootStudioCommand::importJson))))
                .then(Commands.literal("set")
                        .then(Commands.argument("entity", ResourceLocationArgument.id())
                                .then(Commands.argument("item", ResourceLocationArgument.id())
                                        .then(Commands.argument("weight", IntegerArgumentType.integer(1, 1000))
                                                .then(Commands.argument("min", IntegerArgumentType.integer(1, 64))
                                                        .then(Commands.argument("max", IntegerArgumentType.integer(1, 64))
                                                                .executes(LootStudioCommand::set)))))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("entity", ResourceLocationArgument.id())
                                .executes(LootStudioCommand::clear)))
                .then(Commands.literal("reset")
                        .then(Commands.argument("entity", ResourceLocationArgument.id())
                                .executes(LootStudioCommand::reset)))
                .then(Commands.literal("reload").executes(LootStudioCommand::reload));
    }

    private static int list(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        List<EntityType<?>> entities = LootStudioService.listEntities();
        StringBuilder text = new StringBuilder("[infwhat] loot entities: ").append(entities.size());
        int shown = Math.min(entities.size(), 40);
        for (int i = 0; i < shown; i++) {
            text.append('\n').append(EntityType.getKey(entities.get(i)));
        }
        if (entities.size() > shown) {
            text.append("\n... ").append(entities.size() - shown).append(" more");
        }
        source.sendSuccess(new net.minecraft.network.chat.TextComponent(text.toString()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int export(CommandContext<CommandSourceStack> context, boolean named) {
        CommandSourceStack source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            String name = named
                    ? context.getArgument("name", String.class)
                    : table.getPath().replace('/', '_');
            LootStudioService.export(source.getServer(), table, name);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_export",
                    table + " -> " + LootStudioService.safeName(name));
            source.sendSuccess(new net.minecraft.network.chat.TextComponent("[infwhat] exported " + table
                    + " to " + LootStudioService.exportDirectory(source.getServer())
                    .resolve(name.endsWith(".json") ? name : name + ".json")), false);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int importJson(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            String name = context.getArgument("name", String.class);
            LootStudioService.importJson(source.getServer(), table, name);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_import",
                    table + " <- " + name);
            source.sendSuccess(new net.minecraft.network.chat.TextComponent("[infwhat] imported " + name
                    + " for " + table + " and reloaded"), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int set(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            ResourceLocation item = context.getArgument("item", ResourceLocation.class);
            if (ForgeRegistries.ITEMS.getValue(item) == null) {
                throw new IllegalArgumentException("unknown item: " + item);
            }
            int weight = IntegerArgumentType.getInteger(context, "weight");
            int min = IntegerArgumentType.getInteger(context, "min");
            int max = IntegerArgumentType.getInteger(context, "max");
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
            LootStudioService.setSimpleDrop(source.getServer(), table, item, weight, min, max);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_set",
                    table + " item=" + item + " weight=" + weight + " count=" + min + ".." + max);
            source.sendSuccess(new net.minecraft.network.chat.TextComponent("[infwhat] wrote loot override for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int clear(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            LootStudioService.clear(source.getServer(), table);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_clear", table.toString());
            source.sendSuccess(new net.minecraft.network.chat.TextComponent("[infwhat] cleared drops for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int reset(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            boolean removed = LootStudioService.reset(source.getServer(), table);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_reset", table.toString());
            source.sendSuccess(new net.minecraft.network.chat.TextComponent("[infwhat] reset " + table
                    + (removed ? " (override removed)" : " (no override found)")), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int reload(CommandContext<CommandSourceStack> context) {
        CommandSourceStack source = context.getSource();
        try {
            LootStudioService.reload(source.getServer());
            AuditLog.write(source.getServer(), source.getTextName(), "loot_reload", "datapack");
            source.sendSuccess(new net.minecraft.network.chat.TextComponent("[infwhat] loot datapack reload requested"), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static ResourceLocation table(ResourceLocation entityId) {
        EntityType<?> type = ForgeRegistries.ENTITIES.getValue(entityId);
        if (type == null) {
            throw new IllegalArgumentException("unknown entity: " + entityId);
        }
        ResourceLocation table = LootStudioService.defaultLootTable(type);
        if (table == null) {
            throw new IllegalArgumentException("entity has no default loot table: " + entityId);
        }
        return table;
    }

    private static int fail(CommandSourceStack source, Exception error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        InfinityWhat.LOGGER.warn("Loot Studio command failed: {}", message, error);
        source.sendFailure(new net.minecraft.network.chat.TextComponent("[infwhat] loot error: " + message));
        return 0;
    }
}
