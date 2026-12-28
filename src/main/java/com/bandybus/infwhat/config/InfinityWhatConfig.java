package com.bandybus.infwhat.config;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import org.apache.commons.lang3.tuple.Pair;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Configuration for the Infinity generators, stored in {@code config/infwhat.toml}.
 *
 * <ul>
 *   <li>{@code balance.enableInfiniteSource} - master switch for the infinite behaviour.</li>
 *   <li>{@code balance.finiteTankCapacity} - tank size used while the infinite switch is off.</li>
 *   <li>{@code item_filter} / {@code fluid_filter} - per-type id filters. Each has a
 *       {@code mode} ({@link FilterMode#BLACKLIST} by default) and an initially empty
 *       {@code list}. BLACKLIST rejects listed ids; WHITELIST accepts only listed ids.</li>
 * </ul>
 */
public class InfinityWhatConfig {

    /** How a filter list is interpreted. */
    public enum FilterMode {
        /** Everything is allowed except the listed ids. */
        BLACKLIST,
        /** Only the listed ids are allowed. */
        WHITELIST
    }

    public static final ForgeConfigSpec SPEC;
    public static final Common COMMON;

    static {
        Pair<Common, ForgeConfigSpec> pair = new ForgeConfigSpec.Builder().configure(Common::new);
        COMMON = pair.getLeft();
        SPEC = pair.getRight();
    }

    public static class Common {
        public final ForgeConfigSpec.BooleanValue enableInfiniteSource;
        public final ForgeConfigSpec.IntValue energyGeneratorDefaultSideRate;
        public final ForgeConfigSpec.IntValue energyGeneratorDefaultPulseTicks;
        public final ForgeConfigSpec.BooleanValue energyGeneratorAutoChargeDefault;
        public final ForgeConfigSpec.IntValue finiteTankCapacity;
        public final ForgeConfigSpec.LongValue maxItemRatePerSide;
        public final ForgeConfigSpec.LongValue maxItemTotalRate;
        public final ForgeConfigSpec.LongValue maxFluidRatePerSideMb;
        public final ForgeConfigSpec.LongValue maxFluidTotalRateMb;
        public final ForgeConfigSpec.IntValue maxTransportItemRate;
        public final ForgeConfigSpec.IntValue maxTransportFluidRate;
        public final ForgeConfigSpec.IntValue maxTransportEnergyRate;
        public final ForgeConfigSpec.EnumValue<FilterMode> itemFilterMode;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> itemFilterList;
        public final ForgeConfigSpec.EnumValue<FilterMode> fluidFilterMode;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> fluidFilterList;
        public final ForgeConfigSpec.BooleanValue requireOp;
        public final ForgeConfigSpec.BooleanValue dedicatedServerInfinite;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> dimensionBlacklist;
        public final ForgeConfigSpec.ConfigValue<List<? extends String>> dimensionWhitelist;
        public final ForgeConfigSpec.BooleanValue auditEnabled;
        public final ForgeConfigSpec.BooleanValue disableRecipes;
        public final ForgeConfigSpec.IntValue relicUpgradeCooldownTicks;
        public final ForgeConfigSpec.ConfigValue<String> relicUpgradeMaterial;
        public final ForgeConfigSpec.IntValue relicUpgradeMaterialCount;
        public final ForgeConfigSpec.IntValue fastFurnaceOpsPerTick;
        public final ForgeConfigSpec.DoubleValue botanyGrowthMultiplier;
        public final ForgeConfigSpec.DoubleValue botanySpeedUpgradeBonus;
        public final ForgeConfigSpec.IntValue botanyBaseGrowthTicks;
        public final ForgeConfigSpec.IntValue botanyEnergyCapacity;
        public final ForgeConfigSpec.IntValue botanyEnergyPerTick;
        public final ForgeConfigSpec.IntValue botanyWaterCapacity;
        public final ForgeConfigSpec.IntValue botanyWaterPerTick;
        public final ForgeConfigSpec.IntValue botanyOperationTicks;
        public final ForgeConfigSpec.IntValue botanyEnergyPerOperation;
        public final ForgeConfigSpec.IntValue botanyWaterPerOperation;

        public Common(ForgeConfigSpec.Builder builder) {
            builder.comment("Balance options for the Infinity generators.").push("balance");
            this.enableInfiniteSource = builder
                    .comment("Master switch for the infinite behaviour of both generators.",
                            "Fluid generator: if false it behaves like a normal tank limited to finiteTankCapacity.",
                            "Item generator: if false it never becomes an unlimited item source.")
                    .define("enableInfiniteSource", true);
            this.energyGeneratorDefaultSideRate = builder
                    .comment("Default FE/t output rate for each face of a newly placed B1 generator.")
                    .defineInRange("energyGeneratorDefaultSideRate", 100000, 0, Integer.MAX_VALUE);
            this.energyGeneratorDefaultPulseTicks = builder
                    .comment("Default on and off pulse duration in ticks for a newly placed B1 generator.")
                    .defineInRange("energyGeneratorDefaultPulseTicks", 20, 1, 12000);
            this.energyGeneratorAutoChargeDefault = builder
                    .comment("Whether newly placed B1 generators start with owner auto-charge enabled; default off.")
                    .define("energyGeneratorAutoChargeDefault", false);
            this.finiteTankCapacity = builder
                    .comment("Capacity in mB used when enableInfiniteSource is false.")
                    .defineInRange("finiteTankCapacity", 16000, 1, Integer.MAX_VALUE);
            builder.pop();

            builder.comment("Server-side output limits. Rates are per side unless stated otherwise.",
                            "The totals are the sum of all enabled sides; writes above a limit are rejected.")
                    .push("limits");
            this.maxItemRatePerSide = builder
                    .comment("Maximum item rate per side, in items per tick.")
                    .defineInRange("maxItemRatePerSide",
                            (long) Integer.MAX_VALUE, 1L, (long) Integer.MAX_VALUE);
            this.maxItemTotalRate = builder
                    .comment("Maximum total item rate, in items per tick.")
                    .defineInRange("maxItemTotalRate",
                            (long) Integer.MAX_VALUE * 6L, 1L, Long.MAX_VALUE);
            this.maxFluidRatePerSideMb = builder
                    .comment("Maximum fluid rate per side, in mB per tick.")
                    .defineInRange("maxFluidRatePerSideMb",
                            (long) Integer.MAX_VALUE * 1_000L,
                            1L, (long) Integer.MAX_VALUE * 1_000L);
            this.maxFluidTotalRateMb = builder
                    .comment("Maximum total fluid rate, in mB per tick.")
                    .defineInRange("maxFluidTotalRateMb",
                            (long) Integer.MAX_VALUE * 1_000L * 6L, 1L, Long.MAX_VALUE);
            builder.pop();

            builder.comment("Transport Node per-channel caps. The GUI cannot set a value above these.",
                            "Set any cap up to Integer.MAX_VALUE.").push("transport_rates");
            this.maxTransportItemRate = builder
                    .comment("Maximum ITEM rate per source slot per transfer.")
                    .defineInRange("maxItemRate", 64, 1, Integer.MAX_VALUE);
            this.maxTransportFluidRate = builder
                    .comment("Maximum FLUID rate per source tank per transfer, in mB.")
                    .defineInRange("maxFluidRate", 100000, 1, Integer.MAX_VALUE);
            this.maxTransportEnergyRate = builder
                    .comment("Maximum ENERGY rate per source per transfer, in FE.")
                    .defineInRange("maxEnergyRate", 100000, 1, Integer.MAX_VALUE);
            builder.pop();

            builder.comment("Item filter for the item generator.").push("item_filter");
            this.itemFilterMode = builder
                    .comment("BLACKLIST: listed item ids can never be inserted.",
                            "WHITELIST: only listed item ids can be inserted.")
                    .defineEnum("mode", FilterMode.BLACKLIST);
            this.itemFilterList = builder
                    .comment("Item ids (e.g. \"minecraft:diamond\") the mode above applies to.")
                    .defineList("list", List.<String>of(),
                            obj -> obj instanceof String s && s.contains(":"));
            builder.pop();

            builder.comment("Fluid filter for the fluid generator.").push("fluid_filter");
            this.fluidFilterMode = builder
                    .comment("BLACKLIST: listed fluid ids can never be inserted.",
                            "WHITELIST: only listed fluid ids can be inserted.")
                    .defineEnum("mode", FilterMode.BLACKLIST);
            this.fluidFilterList = builder
                    .comment("Fluid ids (e.g. \"minecraft:water\") the mode above applies to.")
                    .defineList("list", List.<String>of(),
                            obj -> obj instanceof String s && s.contains(":"));
            builder.pop();

            builder.comment("Server governance. These values are enforced on the server side.",
                            "Changing them requires a world/server restart unless the mod says otherwise.")
                    .push("governance");
            this.requireOp = builder
                    .comment("If true, only permission level 2 (OP) players may open the generator GUI",
                            "or change generator settings.")
                    .define("requireOp", false);
            this.dedicatedServerInfinite = builder
                    .comment("Dedicated servers must explicitly enable this before generators produce infinite resources.",
                            "Single-player and LAN worlds ignore this switch.")
                    .define("dedicatedServerInfinite", false);
            this.dimensionBlacklist = builder
                    .comment("Dimensions where infinite output is forbidden.",
                            "Example: \"minecraft:overworld\".")
                    .defineList("dimensionBlacklist", List.<String>of(),
                            obj -> obj instanceof String s && s.contains(":"));
            this.dimensionWhitelist = builder
                    .comment("If non-empty, only these dimensions allow infinite output.",
                            "Example: \"minecraft:overworld\".")
                    .defineList("dimensionWhitelist", List.<String>of(),
                            obj -> obj instanceof String s && s.contains(":"));
            this.auditEnabled = builder
                    .comment("Write governance actions to logs/infwhat-audit.log.")
                    .define("auditEnabled", true);
            this.disableRecipes = builder
                    .comment("Remove Infinity What recipes from the server recipe manager.",
                            "Useful for public servers that only want pre-placed generators.")
                    .define("disableRecipes", false);
            builder.pop();

            builder.comment("Relic upgrade totem settings.").push("relic_upgrade");
            this.relicUpgradeCooldownTicks = builder
                    .comment("Ticks before the same player can consume another upgrade totem (0 disables).")
                    .defineInRange("cooldownTicks", 40, 0, 72000);
            this.relicUpgradeMaterial = builder
                    .comment("Item id consumed together with XP for a successful relic upgrade. Set an empty/invalid id or count 0 to disable.")
                    .define("material", "minecraft:diamond");
            this.relicUpgradeMaterialCount = builder
                    .comment("Number of the configured material consumed per successful relic upgrade.")
                    .defineInRange("materialCount", 1, 0, 4096);
            builder.pop();

            builder.comment("Fast furnace batching settings.").push("fast_furnace");
            this.fastFurnaceOpsPerTick = builder
                    .comment("Maximum whole cooking operations per B2 furnace tick; one input type is settled as a batch using long arithmetic.")
                    .defineInRange("opsPerTick", Integer.MAX_VALUE, 1, Integer.MAX_VALUE);
            builder.pop();
            builder.comment("Super hydroponic chamber settings.").push("botany_chamber");
            this.botanyGrowthMultiplier = builder
                    .comment("B3 growth speed multiplier; 2.0 doubles the adapter base speed.")
                    .defineInRange("growthMultiplier", 2.0, 0.01, 100.0);
            this.botanySpeedUpgradeBonus = builder
                    .comment("Extra speed multiplier per speed upgrade item beyond 1.0; 0.5 means +50 percent per item.")
                    .defineInRange("speedUpgradeBonus", 0.5, 0.0, 100.0);
            this.botanyBaseGrowthTicks = builder
                    .comment("Base growth ticks used by B3 seed adapters before the global and plugin multipliers.")
                    .defineInRange("baseGrowthTicks", 1200, 1, 1000000);
            this.botanyEnergyCapacity = builder
                    .comment("B3 initial internal FE buffer capacity.")
                    .defineInRange("energyCapacity", 10000, 0, Integer.MAX_VALUE);
            this.botanyEnergyPerTick = builder
                    .comment("Legacy per-growth-tick FE cost kept for config compatibility; ignored by B3, use energyPerOperation.")
                    .defineInRange("energyPerTick", 0, 0, 1000000);
            this.botanyWaterCapacity = builder
                    .comment("B3 initial internal water buffer capacity in mB. Provisional, not IF-calibrated.")
                    .defineInRange("waterCapacity", 1000, 0, 1000000);
            this.botanyWaterPerTick = builder
                    .comment("Legacy per-growth-tick water cost kept for config compatibility; ignored by B3, use waterPerOperation.")
                    .defineInRange("waterPerTick", 0, 0, 100000);
            this.botanyOperationTicks = builder
                    .comment("Growth ticks between B3 resource operations; Industrial Foregoing default is 100 ticks per operation.")
                    .defineInRange("operationTicks", 100, 1, 120000);
            this.botanyEnergyPerOperation = builder
                    .comment("FE consumed per B3 resource operation; Industrial Foregoing default is 1000 FE per operation.")
                    .defineInRange("energyPerOperation", 1000, 0, Integer.MAX_VALUE);
            this.botanyWaterPerOperation = builder
                    .comment("Water in mB consumed per B3 resource operation; Industrial Foregoing default is 10 mB per operation.")
                    .defineInRange("waterPerOperation", 10, 0, 1000000);
            builder.pop();
        }
    }

    public static boolean infiniteEnabled() {
        return COMMON.enableInfiniteSource.get();
    }

    public static int energyGeneratorDefaultSideRate() {
        return COMMON.energyGeneratorDefaultSideRate.get();
    }

    public static int energyGeneratorDefaultPulseTicks() {
        return COMMON.energyGeneratorDefaultPulseTicks.get();
    }

    public static boolean energyGeneratorAutoChargeDefault() {
        return COMMON.energyGeneratorAutoChargeDefault.get();
    }

    public static boolean requireOp() {
        return COMMON.requireOp.get();
    }

    public static boolean dedicatedServerInfinite() {
        return COMMON.dedicatedServerInfinite.get();
    }

    public static int maxTransportItemRate() {
        return COMMON.maxTransportItemRate.get();
    }

    public static int maxTransportFluidRate() {
        return COMMON.maxTransportFluidRate.get();
    }

    public static int maxTransportEnergyRate() {
        return COMMON.maxTransportEnergyRate.get();
    }

    public static List<? extends String> dimensionBlacklist() {
        return COMMON.dimensionBlacklist.get();
    }

    public static List<? extends String> dimensionWhitelist() {
        return COMMON.dimensionWhitelist.get();
    }

    public static boolean auditEnabled() {
        return COMMON.auditEnabled.get();
    }

    public static boolean disableRecipes() {
        return COMMON.disableRecipes.get();
    }

    public static int relicUpgradeCooldownTicks() {
        return COMMON.relicUpgradeCooldownTicks.get();
    }

    public static String relicUpgradeMaterial() {
        return COMMON.relicUpgradeMaterial.get();
    }

    public static int relicUpgradeMaterialCount() {
        return COMMON.relicUpgradeMaterialCount.get();
    }

    public static int fastFurnaceOpsPerTick() {
        return COMMON.fastFurnaceOpsPerTick.get();
    }

    public static double botanyGrowthMultiplier() {
        return COMMON.botanyGrowthMultiplier.get();
    }

    public static double botanySpeedUpgradeBonus() {
        return COMMON.botanySpeedUpgradeBonus.get();
    }

    public static int botanyBaseGrowthTicks() {
        return COMMON.botanyBaseGrowthTicks.get();
    }

    public static int botanyEnergyCapacity() {
        return COMMON.botanyEnergyCapacity.get();
    }

    public static int botanyEnergyPerTick() {
        return COMMON.botanyEnergyPerTick.get();
    }

    public static int botanyWaterCapacity() {
        return COMMON.botanyWaterCapacity.get();
    }

    public static int botanyWaterPerTick() {
        return COMMON.botanyWaterPerTick.get();
    }

    public static int botanyOperationTicks() {
        return COMMON.botanyOperationTicks.get();
    }

    public static int botanyEnergyPerOperation() {
        return COMMON.botanyEnergyPerOperation.get();
    }

    public static int botanyWaterPerOperation() {
        return COMMON.botanyWaterPerOperation.get();
    }

    public static int finiteCapacity() {
        return COMMON.finiteTankCapacity.get();
    }

    public static long maxItemRatePerSide() {
        return COMMON.maxItemRatePerSide.get();
    }

    public static long maxItemTotalRate() {
        return COMMON.maxItemTotalRate.get();
    }

    public static long maxFluidRatePerSideMb() {
        return COMMON.maxFluidRatePerSideMb.get();
    }

    public static long maxFluidTotalRateMb() {
        return COMMON.maxFluidTotalRateMb.get();
    }

    /** Whether the given item id may be inserted into the item generator. */
    public static boolean isItemAllowed(@Nullable ResourceLocation itemId) {
        return isAllowed(COMMON.itemFilterMode.get(), COMMON.itemFilterList.get(), itemId);
    }

    /** Whether the given fluid id may be inserted into the fluid generator. */
    public static boolean isFluidAllowed(@Nullable ResourceLocation fluidId) {
        return isAllowed(COMMON.fluidFilterMode.get(), COMMON.fluidFilterList.get(), fluidId);
    }

    private static boolean isAllowed(FilterMode mode, List<? extends String> list,
                                     @Nullable ResourceLocation id) {
        if (id == null) {
            return true;
        }
        boolean listed = list.contains(id.toString());
        return mode == FilterMode.BLACKLIST ? !listed : listed;
    }

    public static void register(FMLJavaModLoadingContext context) {
        context.registerConfig(ModConfig.Type.COMMON, SPEC, "infwhat.toml");
    }

    private InfinityWhatConfig() {
    }
}
