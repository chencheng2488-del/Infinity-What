package com.bandybus.infwhat.loot;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.audit.AuditLog;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import java.util.List;
import net.minecraft.class_1299;
import net.minecraft.class_2168;
import net.minecraft.class_2170;
import net.minecraft.class_2232;
import net.minecraft.class_2378;
import net.minecraft.class_2585;
import net.minecraft.class_2960;

/** `/infwhat loot ...` command tree for the Phase 1 Loot Studio. */
public final class LootStudioCommand {

    private LootStudioCommand() {
    }

    public static LiteralArgumentBuilder<class_2168> build() {
        return class_2170.method_9247("loot")
                .then(class_2170.method_9247("list").executes(LootStudioCommand::list))
                .then(class_2170.method_9247("export")
                        .then(class_2170.method_9244("entity", class_2232.method_9441())
                                .executes(context -> export(context, false))
                                .then(class_2170.method_9244("name", StringArgumentType.word())
                                        .executes(context -> export(context, true)))))
                .then(class_2170.method_9247("import")
                        .then(class_2170.method_9244("entity", class_2232.method_9441())
                                .then(class_2170.method_9244("name", StringArgumentType.word())
                                        .executes(LootStudioCommand::importJson))))
                .then(class_2170.method_9247("set")
                        .then(class_2170.method_9244("entity", class_2232.method_9441())
                                .then(class_2170.method_9244("item", class_2232.method_9441())
                                        .then(class_2170.method_9244("weight", IntegerArgumentType.integer(1, 1000))
                                                .then(class_2170.method_9244("min", IntegerArgumentType.integer(1, 64))
                                                        .then(class_2170.method_9244("max", IntegerArgumentType.integer(1, 64))
                                                                .executes(LootStudioCommand::set)))))))
                .then(class_2170.method_9247("clear")
                        .then(class_2170.method_9244("entity", class_2232.method_9441())
                                .executes(LootStudioCommand::clear)))
                .then(class_2170.method_9247("reset")
                        .then(class_2170.method_9244("entity", class_2232.method_9441())
                                .executes(LootStudioCommand::reset)))
                .then(class_2170.method_9247("reload").executes(LootStudioCommand::reload));
    }

    private static int list(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        List<class_1299<?>> entities = LootStudioService.listEntities();
        StringBuilder text = new StringBuilder("[infwhat] loot entities: ").append(entities.size());
        int shown = Math.min(entities.size(), 40);
        for (int i = 0; i < shown; i++) {
            text.append('\n').append(class_1299.method_5890(entities.get(i)));
        }
        if (entities.size() > shown) {
            text.append("\n... ").append(entities.size() - shown).append(" more");
        }
        source.method_9226(new class_2585(text.toString()), false);
        return Command.SINGLE_SUCCESS;
    }

    private static int export(CommandContext<class_2168> context, boolean named) {
        class_2168 source = context.getSource();
        try {
            class_2960 table = table(context.getArgument("entity", class_2960.class));
            String name = named
                    ? context.getArgument("name", String.class)
                    : table.method_12832().replace('/', '_');
            LootStudioService.export(source.method_9211(), table, name);
            AuditLog.write(source.method_9211(), source.method_9214(), "loot_export",
                    table + " -> " + LootStudioService.safeName(name));
            source.method_9226(new class_2585("[infwhat] exported " + table
                    + " to " + LootStudioService.exportDirectory(source.method_9211())
                    .resolve(name.endsWith(".json") ? name : name + ".json")), false);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int importJson(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        try {
            class_2960 table = table(context.getArgument("entity", class_2960.class));
            String name = context.getArgument("name", String.class);
            LootStudioService.importJson(source.method_9211(), table, name);
            AuditLog.write(source.method_9211(), source.method_9214(), "loot_import",
                    table + " <- " + name);
            source.method_9226(new class_2585("[infwhat] imported " + name
                    + " for " + table + " and reloaded"), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int set(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        try {
            class_2960 table = table(context.getArgument("entity", class_2960.class));
            class_2960 item = context.getArgument("item", class_2960.class);
            if (!class_2378.field_11142.method_17966(item).isPresent()) {
                throw new IllegalArgumentException("unknown item: " + item);
            }
            int weight = IntegerArgumentType.getInteger(context, "weight");
            int min = IntegerArgumentType.getInteger(context, "min");
            int max = IntegerArgumentType.getInteger(context, "max");
            if (min > max) {
                throw new IllegalArgumentException("min must be <= max");
            }
            LootStudioService.setSimpleDrop(source.method_9211(), table, item, weight, min, max);
            AuditLog.write(source.method_9211(), source.method_9214(), "loot_set",
                    table + " item=" + item + " weight=" + weight + " count=" + min + ".." + max);
            source.method_9226(new class_2585("[infwhat] wrote loot override for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int clear(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        try {
            class_2960 table = table(context.getArgument("entity", class_2960.class));
            LootStudioService.clear(source.method_9211(), table);
            AuditLog.write(source.method_9211(), source.method_9214(), "loot_clear", table.toString());
            source.method_9226(new class_2585("[infwhat] cleared drops for " + table), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int reset(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        try {
            class_2960 table = table(context.getArgument("entity", class_2960.class));
            boolean removed = LootStudioService.reset(source.method_9211(), table);
            AuditLog.write(source.method_9211(), source.method_9214(), "loot_reset", table.toString());
            source.method_9226(new class_2585("[infwhat] reset " + table
                    + (removed ? " (override removed)" : " (no override found)")), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static int reload(CommandContext<class_2168> context) {
        class_2168 source = context.getSource();
        try {
            LootStudioService.reload(source.method_9211());
            AuditLog.write(source.method_9211(), source.method_9214(), "loot_reload", "datapack");
            source.method_9226(new class_2585("[infwhat] loot datapack reload requested"), true);
            return Command.SINGLE_SUCCESS;
        } catch (Exception error) {
            return fail(source, error);
        }
    }

    private static class_2960 table(class_2960 entityId) {
        class_1299<?> type = class_2378.field_11145.method_17966(entityId)
                .orElseThrow(() -> new IllegalArgumentException("unknown entity: " + entityId));
        class_2960 table = LootStudioService.defaultLootTable(type);
        if (table == null) {
            throw new IllegalArgumentException("entity has no default loot table: " + entityId);
        }
        return table;
    }

    private static int fail(class_2168 source, Exception error) {
        String message = error.getMessage() == null ? error.getClass().getSimpleName() : error.getMessage();
        InfinityWhat.LOGGER.warn("Loot Studio command failed: {}", message, error);
        source.method_9213(new class_2585("[infwhat] loot error: " + message));
        return 0;
    }
}
