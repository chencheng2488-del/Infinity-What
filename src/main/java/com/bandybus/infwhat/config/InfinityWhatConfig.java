package com.bandybus.infwhat.config;

import net.minecraftforge.common.config.Configuration;

import javax.annotation.Nullable;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Configuration for the Infinity generators, stored in {@code config/infwhat.cfg}.
 * The categories and keys mirror the modern release.
 */
public final class InfinityWhatConfig {

    /** How a filter list is interpreted. */
    public enum FilterMode {
        /** Everything is allowed except the listed ids. */
        BLACKLIST,
        /** Only the listed ids are allowed. */
        WHITELIST
    }

    private static Configuration configuration;
    private static File configFile;
    private static boolean infiniteEnabled = true;
    private static int finiteCapacity = 16000;
    private static long maxItemRatePerSide = Integer.MAX_VALUE;
    private static long maxItemTotalRate = (long) Integer.MAX_VALUE * 6L;
    private static long maxFluidRatePerSideMb = (long) Integer.MAX_VALUE * 1000L;
    private static long maxFluidTotalRateMb = (long) Integer.MAX_VALUE * 1000L * 6L;
    private static FilterMode itemFilterMode = FilterMode.BLACKLIST;
    private static FilterMode fluidFilterMode = FilterMode.BLACKLIST;
    private static List<String> itemFilterList = new ArrayList<String>();
    private static List<String> fluidFilterList = new ArrayList<String>();
    private static int maxTransportItemRate = 64;
    private static int maxTransportFluidRate = 100000;
    private static int maxTransportEnergyRate = 100000;
    private static boolean requireOp = false;
    private static boolean dedicatedServerInfinite = false;
    private static List<String> dimensionBlacklist = new ArrayList<String>();
    private static List<String> dimensionWhitelist = new ArrayList<String>();
    private static boolean auditEnabled = true;
    private static boolean disableRecipes = false;

    private InfinityWhatConfig() {
    }

    /** Loads (and creates on first launch) the configuration file. */
    public static void load(File file) {
        configFile = file;
        configuration = new Configuration(file);
        configuration.load();

        configuration.setCategoryComment("balance",
                "Balance options for the Infinity generators.");
        infiniteEnabled = configuration.getBoolean("enableInfiniteSource", "balance", true,
                "Master switch for the infinite behaviour of both generators.\n"
                        + "Fluid generator: if false it behaves like a normal tank limited to finiteTankCapacity.\n"
                        + "Item generator: if false it never becomes an unlimited item source.");
        finiteCapacity = configuration.getInt("finiteTankCapacity", "balance", 16000, 1,
                Integer.MAX_VALUE, "Capacity in mB used when enableInfiniteSource is false.");

        configuration.setCategoryComment("limits",
                "Server-side output limits. Rates are per side unless stated otherwise.\n"
                        + "The totals are the sum of all enabled sides; writes above a limit are rejected.");
        maxItemRatePerSide = readLong("maxItemRatePerSide", "limits", Integer.MAX_VALUE,
                1L, Integer.MAX_VALUE, "Maximum item rate per side, in items per tick.");
        maxItemTotalRate = readLong("maxItemTotalRate", "limits",
                (long) Integer.MAX_VALUE * 6L, 1L, Long.MAX_VALUE,
                "Maximum total item rate, in items per tick.");
        maxFluidRatePerSideMb = readLong("maxFluidRatePerSideMb", "limits",
                (long) Integer.MAX_VALUE * 1000L, 1L, (long) Integer.MAX_VALUE * 1000L,
                "Maximum fluid rate per side, in mB per tick.");
        maxFluidTotalRateMb = readLong("maxFluidTotalRateMb", "limits",
                (long) Integer.MAX_VALUE * 1000L * 6L, 1L, Long.MAX_VALUE,
                "Maximum total fluid rate, in mB per tick.");

        configuration.setCategoryComment("transport_rates",
                "Transport Node per-channel caps. The GUI cannot set a value above these.");
        maxTransportItemRate = configuration.getInt("maxItemRate", "transport_rates", 64, 1,
                Integer.MAX_VALUE, "Maximum ITEM rate per source slot per transfer.");
        maxTransportFluidRate = configuration.getInt("maxFluidRate", "transport_rates", 100000,
                1, Integer.MAX_VALUE,
                "Maximum FLUID rate per source tank per transfer, in mB.");
        maxTransportEnergyRate = configuration.getInt("maxEnergyRate", "transport_rates", 100000,
                1, Integer.MAX_VALUE,
                "Maximum ENERGY rate per source per transfer, in FE.");

        configuration.setCategoryComment("item_filter", "Item filter for the item generator.");
        itemFilterMode = readFilterMode("item_filter", "mode");
        itemFilterList = sanitize(configuration.getStringList("list", "item_filter",
                new String[0], "Item ids (e.g. \"minecraft:diamond\") the mode above applies to."));

        configuration.setCategoryComment("fluid_filter", "Fluid filter for the fluid generator.");
        fluidFilterMode = readFilterMode("fluid_filter", "mode");
        fluidFilterList = sanitize(configuration.getStringList("list", "fluid_filter",
                new String[0], "Fluid ids (e.g. \"minecraft:water\") the mode above applies to."));

        configuration.setCategoryComment("governance",
                "Server governance. Values are enforced on the server side; /infwhat reload\n"
                        + "re-reads this file without restarting.");
        requireOp = configuration.getBoolean("requireOp", "governance", false,
                "If true, only permission level 2 (OP) players may open the generator GUI.");
        dedicatedServerInfinite = configuration.getBoolean("dedicatedServerInfinite", "governance",
                false, "Dedicated servers must explicitly enable this before generators produce"
                        + " infinite resources.");
        dimensionBlacklist = sanitizeDimensions(configuration.getStringList("dimensionBlacklist",
                "governance", new String[0],
                "Dimensions where infinite output is forbidden. Example: minecraft:overworld"));
        dimensionWhitelist = sanitizeDimensions(configuration.getStringList("dimensionWhitelist",
                "governance", new String[0],
                "If non-empty, only these dimensions allow infinite output."));
        auditEnabled = configuration.getBoolean("auditEnabled", "governance", true,
                "Write governance actions to logs/infwhat-audit.log.");
        disableRecipes = configuration.getBoolean("disableRecipes", "governance", false,
                "Remove Infinity What recipes from the server recipe manager.");

        if (configuration.hasChanged()) {
            configuration.save();
        }
    }

    /** Re-reads the config from disk; used by {@code /infwhat reload}. */
    public static boolean reload() {
        if (configFile == null) {
            return false;
        }
        try {
            load(configFile);
            return true;
        } catch (RuntimeException error) {
            return false;
        }
    }

    /** Reads one long limit; stored as text so values above the int range survive a round trip. */
    private static long readLong(String key, String category, long defaultValue, long min, long max,
                                 String comment) {
        String value = configuration.getString(key, category, Long.toString(defaultValue), comment);
        long parsed;
        try {
            parsed = Long.parseLong(value.trim());
        } catch (NumberFormatException exception) {
            parsed = defaultValue;
        }
        return Math.max(min, Math.min(max, parsed));
    }

    private static FilterMode readFilterMode(String category, String key) {
        String value = configuration.getString(key, category, FilterMode.BLACKLIST.name(),
                "BLACKLIST: listed ids are rejected.\nWHITELIST: only listed ids are accepted.",
                new String[]{FilterMode.BLACKLIST.name(), FilterMode.WHITELIST.name()});
        try {
            return FilterMode.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException exception) {
            return FilterMode.BLACKLIST;
        }
    }

    private static List<String> sanitize(String[] values) {
        List<String> result = new ArrayList<String>();
        for (String value : values) {
            if (value != null && value.trim().contains(":")) {
                result.add(value.trim());
            }
        }
        return result;
    }

    /** Dimension ids may be namespaced names, bare names or numeric ids. */
    private static List<String> sanitizeDimensions(String[] values) {
        List<String> result = new ArrayList<String>();
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                result.add(value.trim());
            }
        }
        return result;
    }

    public static boolean infiniteEnabled() {
        return infiniteEnabled;
    }

    public static int finiteCapacity() {
        return finiteCapacity;
    }

    public static long maxItemRatePerSide() {
        return maxItemRatePerSide;
    }

    public static long maxItemTotalRate() {
        return maxItemTotalRate;
    }

    public static long maxFluidRatePerSideMb() {
        return maxFluidRatePerSideMb;
    }

    public static long maxFluidTotalRateMb() {
        return maxFluidTotalRateMb;
    }

    public static int maxTransportItemRate() {
        return maxTransportItemRate;
    }

    public static int maxTransportFluidRate() {
        return maxTransportFluidRate;
    }

    public static int maxTransportEnergyRate() {
        return maxTransportEnergyRate;
    }

    public static boolean requireOp() {
        return requireOp;
    }

    public static boolean dedicatedServerInfinite() {
        return dedicatedServerInfinite;
    }

    public static List<String> dimensionBlacklist() {
        return dimensionBlacklist;
    }

    public static List<String> dimensionWhitelist() {
        return dimensionWhitelist;
    }

    public static boolean auditEnabled() {
        return auditEnabled;
    }

    public static boolean disableRecipes() {
        return disableRecipes;
    }

    /** Whether the given item id may be inserted into the item generator. */
    public static boolean isItemAllowed(@Nullable String itemId) {
        return isAllowed(itemFilterMode, itemFilterList, itemId);
    }

    /** Whether the given fluid id may be inserted into the fluid generator. */
    public static boolean isFluidAllowed(@Nullable String fluidId) {
        return isAllowed(fluidFilterMode, fluidFilterList, fluidId);
    }

    private static boolean isAllowed(FilterMode mode, List<String> list, @Nullable String id) {
        if (id == null) {
            return true;
        }
        boolean listed = list.contains(id);
        return mode == FilterMode.BLACKLIST ? !listed : listed;
    }
}
