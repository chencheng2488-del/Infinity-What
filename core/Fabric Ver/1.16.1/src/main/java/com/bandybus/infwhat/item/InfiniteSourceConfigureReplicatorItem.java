package com.bandybus.infwhat.item;

import com.bandybus.infwhat.block.RedstoneMode;
import com.bandybus.infwhat.block.entity.InfFluidGeneratorBlockEntity;
import com.bandybus.infwhat.block.entity.InfItemGeneratorBlockEntity;
import java.util.List;
import net.minecraft.class_124;
import net.minecraft.class_1268;
import net.minecraft.class_1269;
import net.minecraft.class_1271;
import net.minecraft.class_1657;
import net.minecraft.class_1792;
import net.minecraft.class_1799;
import net.minecraft.class_1836;
import net.minecraft.class_1838;
import net.minecraft.class_1937;
import net.minecraft.class_2350;
import net.minecraft.class_239;
import net.minecraft.class_2487;
import net.minecraft.class_2561;
import net.minecraft.class_2586;
import net.minecraft.class_2588;
import net.minecraft.class_3959;

/** Sneak-use copies a generator configuration; regular use pastes it onto a matching generator. */
public class InfiniteSourceConfigureReplicatorItem extends class_1792 {
    private static final String TAG_CONFIGURATION = "Configuration";
    private static final String KEY_MODE = "PasteMode";
    private static final String KEY_TYPE = "Type";
    private static final String KEY_OUTPUT_ENABLED = "OutputEnabled";
    private static final String KEY_OUTPUT_SIDES = "OutputSides";
    private static final String KEY_REDSTONE_MODE = "RedstoneMode";
    private static final String KEY_PULSE_ON = "PulseOnTicks";
    private static final String KEY_PULSE_OFF = "PulseOffTicks";
    private static final String KEY_BATCH_SIZE = "BatchSize";
    /** Legacy single-rate key, only read from cards created before 2.2. */
    private static final String KEY_OUTPUT_RATE = "OutputRate";
    private static final String KEY_INFINITE_MODE = "InfiniteMode";
    private static final String[] SIDE_RATE_KEYS = createSideRateKeys();

    public InfiniteSourceConfigureReplicatorItem(class_1793 properties) {
        super(properties);
    }

    @Override
    public class_1269 method_7884(class_1838 context) {
        class_1937 level = context.method_8045();
        class_2586 target = level.method_8321(context.method_8037());
        boolean itemTarget = target instanceof InfItemGeneratorBlockEntity;
        boolean fluidTarget = target instanceof InfFluidGeneratorBlockEntity;
        if (!itemTarget && !fluidTarget) {
            // Sneak-use on a non-generator block must not fall through to use(Level, Player, ...),
            // which is reserved for clearing the card in air.
            return context.method_8036() != null && context.method_8036().method_5715()
                    ? class_1269.field_21466 : class_1269.field_5811;
        }

        if (level.field_9236) return class_1269.field_5812;
        if (context.method_8036() == null) return class_1269.field_5811;
        if (!com.bandybus.infwhat.governance.ServerGovernance.canUse(context.method_8036())
                || !com.bandybus.infwhat.governance.ServerGovernance.isDimensionAllowed(level)) {
            show(context, "message.infwhat.replicator.denied", class_124.field_1061);
            return class_1269.field_21466;
        }
        class_1799 card = context.method_8041();
        if (context.method_8036().method_5715()) {
            copyConfiguration(card, target, itemTarget);
            show(context, "message.infwhat.replicator.copied", class_124.field_1060);
            return class_1269.field_21466;
        }

        class_2487 root = card.method_7969();
        if (root == null || !root.method_10545(TAG_CONFIGURATION)) {
            show(context, "message.infwhat.replicator.empty", class_124.field_1061);
            return class_1269.field_21466;
        }
        class_2487 config = root.method_10562(TAG_CONFIGURATION);
        String expectedType = itemTarget ? "item" : "fluid";
        if (!config.method_10558(KEY_TYPE).equals(expectedType)) {
            show(context, "message.infwhat.replicator.type_mismatch", class_124.field_1061);
            return class_1269.field_21466;
        }

        boolean outputEnabled = config.method_10577(KEY_OUTPUT_ENABLED);
        int sideMask = config.method_10550(KEY_OUTPUT_SIDES);
        ReplicatorPasteMode pasteMode = getPasteMode(card);
        boolean applied;
        if (itemTarget) {
            InfItemGeneratorBlockEntity generator = (InfItemGeneratorBlockEntity) target;
            switch (pasteMode) {
                case OUTPUT:
                    applied = generator.applyOutputState(outputEnabled, sideMask);
                    break;
                case RATE:
                    applied = generator.applyRates(readItemRates(config));
                    break;
                case REDSTONE:
                    applied = generator.applyRedstoneConfiguration(
                            RedstoneMode.byId(config.method_10550(KEY_REDSTONE_MODE)),
                            readPulse(config, KEY_PULSE_ON), readPulse(config, KEY_PULSE_OFF));
                    break;
                case BATCH:
                    applied = generator.setBatchSize(readBatch(config));
                    break;
                case ALL:
                default:
                    applied = generator.applyFullConfiguration(outputEnabled, sideMask,
                            readItemRates(config), config.method_10577(KEY_INFINITE_MODE))
                            && generator.setBatchSize(readBatch(config));
                    break;
            }
        } else {
            InfFluidGeneratorBlockEntity generator = (InfFluidGeneratorBlockEntity) target;
            switch (pasteMode) {
                case OUTPUT:
                    applied = generator.applyOutputState(outputEnabled, sideMask);
                    break;
                case RATE:
                    applied = generator.applyRates(readFluidRates(config));
                    break;
                case REDSTONE:
                    applied = generator.applyRedstoneConfiguration(
                            RedstoneMode.byId(config.method_10550(KEY_REDSTONE_MODE)),
                            readPulse(config, KEY_PULSE_ON), readPulse(config, KEY_PULSE_OFF));
                    break;
                case BATCH:
                    applied = generator.setBatchSize(readBatch(config));
                    break;
                case ALL:
                default:
                    applied = generator.applyFullConfiguration(outputEnabled, sideMask,
                            readFluidRates(config))
                            && generator.setBatchSize(readBatch(config));
                    break;
            }
        }
        if (!applied) {
            show(context, "message.infwhat.replicator.rejected", class_124.field_1061);
            return class_1269.field_21466;
        }
        show(context, "message.infwhat.replicator.pasted_mode", class_124.field_1060,
                modeName(pasteMode));
        return class_1269.field_21466;
    }

    @Override
    public class_1271<class_1799> method_7836(class_1937 level, class_1657 player, class_1268 hand) {
        class_1799 card = player.method_5998(hand);
        if (!player.method_5715()) {
            // Regular air use cycles the paste mode; sneak-air keeps its 2.2 clear action.
            // Ignore the fall-through use() that follows a normal block interaction.
            // A miss still returns a BlockHitResult, so the hit type must be checked instead.
            if (method_7872(level, player, class_3959.class_242.field_1348).method_17783()
                    != class_239.class_240.field_1333) {
                return class_1271.method_22430(card);
            }
            if (level.field_9236) {
                return class_1271.method_22427(card);
            }
            ReplicatorPasteMode mode = getPasteMode(card).next();
            card.method_7948().method_10569(KEY_MODE, mode.ordinal());
            show(player, "message.infwhat.replicator.mode", class_124.field_1075, modeName(mode));
            return class_1271.method_22428(card);
        }
        if (level.field_9236) {
            return class_1271.method_22427(card);
        }
        class_2487 root = card.method_7969();
        if (root == null || !root.method_10545(TAG_CONFIGURATION)) {
            show(player, "message.infwhat.replicator.empty", class_124.field_1061);
            return class_1271.method_22428(card);
        }
        root.method_10551(TAG_CONFIGURATION);
        card.method_7980(root);
        show(player, "message.infwhat.replicator.cleared", class_124.field_1060);
        return class_1271.method_22428(card);
    }

    private static ReplicatorPasteMode getPasteMode(class_1799 card) {
        class_2487 root = card.method_7969();
        return root == null ? ReplicatorPasteMode.ALL
                : ReplicatorPasteMode.byId(root.method_10550(KEY_MODE));
    }

    private static class_2561 modeName(ReplicatorPasteMode mode) {
        return new class_2588(
                "item.infwhat.infinite_source_config_replicator.mode." + mode.key());
    }

    private static int readPulse(class_2487 config, String key) {
        if (!config.method_10545(key)) {
            return InfItemGeneratorBlockEntity.DEFAULT_PULSE_TICKS;
        }
        return Math.max(InfItemGeneratorBlockEntity.MIN_PULSE_TICKS,
                Math.min(InfItemGeneratorBlockEntity.MAX_PULSE_TICKS, config.method_10550(key)));
    }

    private static int readBatch(class_2487 config) {
        int size = config.method_10545(KEY_BATCH_SIZE)
                ? config.method_10550(KEY_BATCH_SIZE) : InfItemGeneratorBlockEntity.DEFAULT_BATCH_SIZE;
        return Math.max(InfItemGeneratorBlockEntity.MIN_BATCH_SIZE,
                Math.min(InfItemGeneratorBlockEntity.MAX_BATCH_SIZE, size));
    }

    private static int[] readItemRates(class_2487 config) {
        int[] rates = new int[class_2350.values().length];
        boolean hasSideRates = config.method_10545(SIDE_RATE_KEYS[0]);
        int legacyRate = Math.max(1, config.method_10545(KEY_OUTPUT_RATE)
                ? config.method_10550(KEY_OUTPUT_RATE) : 1);
        for (class_2350 direction : class_2350.values()) {
            int index = direction.method_10146();
            rates[index] = hasSideRates
                    ? (config.method_10545(SIDE_RATE_KEYS[index])
                            ? config.method_10550(SIDE_RATE_KEYS[index]) : legacyRate)
                    : legacyRate;
        }
        return rates;
    }

    private static long[] readFluidRates(class_2487 config) {
        long[] rates = new long[class_2350.values().length];
        boolean hasSideRates = config.method_10545(SIDE_RATE_KEYS[0]);
        long legacyRate = Math.max(1L, config.method_10545(KEY_OUTPUT_RATE)
                ? config.method_10537(KEY_OUTPUT_RATE) : 1L);
        for (class_2350 direction : class_2350.values()) {
            int index = direction.method_10146();
            rates[index] = hasSideRates
                    ? (config.method_10545(SIDE_RATE_KEYS[index])
                            ? config.method_10537(SIDE_RATE_KEYS[index]) : legacyRate)
                    : legacyRate;
        }
        return rates;
    }

    private static void copyConfiguration(class_1799 card, class_2586 target, boolean itemTarget) {
        class_2487 config = new class_2487();
        if (itemTarget) {
            InfItemGeneratorBlockEntity generator = (InfItemGeneratorBlockEntity) target;
            config.method_10582(KEY_TYPE, "item");
            config.method_10556(KEY_OUTPUT_ENABLED, generator.isOutputEnabled());
            config.method_10569(KEY_OUTPUT_SIDES, generator.getOutputSideMask());
            config.method_10556(KEY_INFINITE_MODE, generator.isInfiniteModeEnabled());
            config.method_10569(KEY_REDSTONE_MODE, generator.getRedstoneMode().ordinal());
            config.method_10569(KEY_PULSE_ON, generator.getPulseOnTicks());
            config.method_10569(KEY_PULSE_OFF, generator.getPulseOffTicks());
            config.method_10569(KEY_BATCH_SIZE, generator.getBatchSize());
            for (class_2350 direction : class_2350.values()) {
                config.method_10569(SIDE_RATE_KEYS[direction.method_10146()],
                        generator.getSideRate(direction));
            }
        } else {
            InfFluidGeneratorBlockEntity generator = (InfFluidGeneratorBlockEntity) target;
            config.method_10582(KEY_TYPE, "fluid");
            config.method_10556(KEY_OUTPUT_ENABLED, generator.isOutputEnabled());
            config.method_10569(KEY_OUTPUT_SIDES, generator.getOutputSideMask());
            config.method_10569(KEY_REDSTONE_MODE, generator.getRedstoneMode().ordinal());
            config.method_10569(KEY_PULSE_ON, generator.getPulseOnTicks());
            config.method_10569(KEY_PULSE_OFF, generator.getPulseOffTicks());
            config.method_10569(KEY_BATCH_SIZE, generator.getBatchSize());
            for (class_2350 direction : class_2350.values()) {
                config.method_10544(SIDE_RATE_KEYS[direction.method_10146()],
                        generator.getSideRateMb(direction));
            }
        }
        card.method_7948().method_10566(TAG_CONFIGURATION, config);
    }

    private static String[] createSideRateKeys() {
        class_2350[] directions = class_2350.values();
        String[] keys = new String[directions.length];
        for (class_2350 direction : directions) {
            String name = direction.method_10151();
            keys[direction.method_10146()] = "SideRate"
                    + Character.toUpperCase(name.charAt(0)) + name.substring(1);
        }
        return keys;
    }

    private static void show(class_1838 context, String translationKey, class_124 color) {
        context.method_8036().method_7353(
                new class_2588(translationKey).method_27692(color), true);
    }

    private static void show(class_1838 context, String translationKey, class_124 color,
                             class_2561 argument) {
        context.method_8036().method_7353(
                new class_2588(translationKey, argument).method_27692(color), true);
    }

    private static void show(class_1657 player, String translationKey, class_124 color) {
        player.method_7353(
                new class_2588(translationKey).method_27692(color), true);
    }

    private static void show(class_1657 player, String translationKey, class_124 color,
                             class_2561 argument) {
        player.method_7353(
                new class_2588(translationKey, argument).method_27692(color), true);
    }

    @Override
    public void method_7851(class_1799 stack, class_1937 level,
                                List<class_2561> tooltip, class_1836 flag) {
        super.method_7851(stack, level, tooltip, flag);
        class_2487 root = stack.method_7969();
        if (root != null && root.method_10545(TAG_CONFIGURATION)) {
            String type = root.method_10562(TAG_CONFIGURATION).method_10558(KEY_TYPE);
            tooltip.add(new class_2588("item.infwhat.infinite_source_config_replicator.saved",
                    new class_2588("item.infwhat.infinite_source_config_replicator.type." + type))
                    .method_27692(class_124.field_1080));
        } else {
            tooltip.add(new class_2588("item.infwhat.infinite_source_config_replicator.empty")
                    .method_27692(class_124.field_1080));
        }
        ReplicatorPasteMode mode = getPasteMode(stack);
        tooltip.add(new class_2588("item.infwhat.infinite_source_config_replicator.mode",
                        modeName(mode))
                .method_27692(class_124.field_1075));
        tooltip.add(new class_2588("item.infwhat.infinite_source_config_replicator.fields",
                        new class_2588(
                                "item.infwhat.infinite_source_config_replicator.fields." + mode.key()))
                .method_27692(class_124.field_1063));
        tooltip.add(new class_2588("item.infwhat.infinite_source_config_replicator.instructions")
                .method_27692(class_124.field_1063));
    }
}
