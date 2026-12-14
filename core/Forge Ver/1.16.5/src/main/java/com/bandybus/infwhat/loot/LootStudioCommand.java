package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.command.CommandSource;
import net.minecraft.command.Commands;
import net.minecraft.command.arguments.ResourceLocationArgument;
import net.minecraft.entity.EntityType;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.StringTextComponent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;

/** `/infwhat loot ...` Phase 1 command tree for 1.16.5. */
public final class LootStudioCommand {

    private LootStudioCommand() {
    }

    public static LiteralArgumentBuilder<CommandSource> build() {
        return Commands.literal("loot")
                .then(Commands.literal("list").executes(LootStudioCommand::list))
                .then(Commands.literal("export")
                        .then(Commands.argument("entity", new ResourceLocationArgument())
                                .executes(context -> export(context, false))
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(context -> export(context, true)))))
                .then(Commands.literal("import")
                        .then(Commands.argument("entity", new ResourceLocationArgument())
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(LootStudioCommand::importJson))))
                .then(Commands.literal("set")
                        .then(Commands.argument("entity", new ResourceLocationArgument())
                                .then(Commands.argument("item", new ResourceLocationArgument())
                                        .then(Commands.argument("weight", IntegerArgumentType.integer(1, 1000))
                                                .then(Commands.argument("min", IntegerArgumentType.integer(1, 64))
                                                        .then(Commands.argument("max", IntegerArgumentType.integer(1, 64))
                                                                .executes(LootStudioCommand::set)))))))
                .then(Commands.literal("clear")
                        .then(Commands.argument("entity", new ResourceLocationArgument())
                                .executes(LootStudioCommand::clear)))
                .then(Commands.literal("reset")
                        .then(Commands.argument("entity", new ResourceLocationArgument())
                                .executes(LootStudioCommand::reset)))
                .then(Commands.literal("reload").executes(LootStudioCommand::reload));
    }

    private static int list(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        List<EntityType<?>> entities = LootStudioService.listEntities();
        StringBuilder text = new StringBuilder("[infwhat] loot entities: ").append(entities.size());
        int shown = Math.min(entities.size(), 30);
        for (int i = 0; i < shown; i++) {
            text.append('\n').append(entities.get(i).getRegistryName());
        }
        if (entities.size() > shown) {
            text.append("\n... ").append(entities.size() - shown).append(" more");
        }
        source.sendSuccess(new StringTextComponent(text.toString()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int export(CommandContext<CommandSource> context, boolean named) {
        CommandSource source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            String name = named ? context.getArgument("name", String.class)
                    : table.getPath().replace('/', '_');
            LootStudioService.export(source.getServer(), table, name);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_export", table + " -> " + name);
            source.sendSuccess(new StringTextComponent("[infwhat] exported " + table + " to "
                    + LootStudioService.safeName(name)), false);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int importJson(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            String name = context.getArgument("name", String.class);
            LootStudioService.importJson(source.getServer(), table, name);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_import", table + " <- " + name);
            source.sendSuccess(new StringTextComponent("[infwhat] imported " + name + " for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int set(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            ResourceLocation item = context.getArgument("item", ResourceLocation.class);
            if (!ForgeRegistries.ITEMS.containsKey(item)) {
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
            source.sendSuccess(new StringTextComponent("[infwhat] wrote loot override for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int clear(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            LootStudioService.clear(source.getServer(), table);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_clear", table.toString());
            source.sendSuccess(new StringTextComponent("[infwhat] cleared drops for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int reset(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        try {
            ResourceLocation table = table(context.getArgument("entity", ResourceLocation.class));
            boolean removed = LootStudioService.reset(source.getServer(), table);
            AuditLog.write(source.getServer(), source.getTextName(), "loot_reset", table.toString());
            source.sendSuccess(new StringTextComponent("[infwhat] reset " + table
                    + (removed ? " (override removed)" : " (no override found)")), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int reload(CommandContext<CommandSource> context) {
        CommandSource source = context.getSource();
        try {
            LootStudioService.reload(source.getServer());
            AuditLog.write(source.getServer(), source.getTextName(), "loot_reload", "datapack");
            source.sendSuccess(new StringTextComponent("[infwhat] loot datapack reload requested"), true);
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

    private static int fail(CommandSource source, Exception error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        InfinityWhat.LOGGER.warn("Loot Studio command failed: {}", message, error);
        source.sendFailure(new StringTextComponent("[infwhat] loot error: " + message));
        return 0;
    }
}