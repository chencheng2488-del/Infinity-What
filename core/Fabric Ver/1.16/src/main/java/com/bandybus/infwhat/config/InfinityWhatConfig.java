package com.bandybus.infwhat.config;

import com.bandybus.infwhat.InfinityWhat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.ResourceLocation;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Configuration for the Infinity generators, stored in {@code config/infwhat.toml}.
 *
 * <ul>
 *   <li>{@code balance.enableInfiniteSource} - master switch for the infinite behaviour.</li>
 *   <li>{@code balance.finiteTankCapacity} - tank size used while the infinite switch is off.</li>
 *   <li>{@code limits.*} - server-side per-side and total rate limits.</li>
 *   <li>{@code item_filter} / {@code fluid_filter} - per-type id filters. Each has a
 *       {@code mode} ({@link FilterMode#BLACKLIST} by default) and an initially empty
 *       {@code list}. BLACKLIST rejects listed ids; WHITELIST accepts only listed ids.</li>
 * </ul>
 *
 * Fabric has no config system, so this class contains a deliberately small TOML reader: it only
 * understands the sections, booleans, integers, longs, strings and string arrays used above.
 */
public class InfinityWhatConfig {

    /** How a filter list is interpreted. */
    public enum FilterMode {
        /** Everything is allowed except the listed ids. */
        BLACKLIST,
        /** Only the listed ids are allowed. */
        WHITELIST
    }

    private static final String FILE_NAME = "infwhat.toml";
    private static final int DEFAULT_FINITE_CAPACITY = 16000;
    private static final long DEFAULT_MAX_ITEM_RATE_PER_SIDE = Integer.MAX_VALUE;
    private static final long DEFAULT_MAX_ITEM_TOTAL_RATE = (long) Integer.MAX_VALUE * 6L;
    private static final long DEFAULT_MAX_FLUID_RATE_PER_SIDE_MB = (long) Integer.MAX_VALUE * 1_000L;
    private static final long DEFAULT_MAX_FLUID_TOTAL_RATE_MB =
            (long) Integer.MAX_VALUE * 1_000L * 6L;
    private static final int DEFAULT_MAX_TRANSPORT_ITEM_RATE = 64;
    private static final int DEFAULT_MAX_TRANSPORT_FLUID_RATE = 100_000;
    private static final int DEFAULT_MAX_TRANSPORT_ENERGY_RATE = 100_000;

    private static final String DEFAULT_FILE = ""
            + "# Infinity What configuration.\n"
            + "# Invalid values fall back to the defaults below.\n"
            + "\n"
            + "[balance]\n"
            + "# Master switch for the infinite behaviour of both generators.\n"
            + "# Fluid generator: if false it behaves like a normal tank limited to finiteTankCapacity.\n"
            + "# Item generator: if false it never becomes an unlimited item source.\n"
            + "enableInfiniteSource = true\n"
            + "# Capacity in mB used when enableInfiniteSource is false.\n"
            + "finiteTankCapacity = 16000\n"
            + "\n"
            + "[limits]\n"
            + "# Server-side output limits. Rates are per side unless stated otherwise.\n"
            + "# The totals are the sum of all enabled sides; writes above a limit are rejected.\n"
            + "maxItemRatePerSide = 2147483647\n"
            + "maxItemTotalRate = 12884901882\n"
            + "maxFluidRatePerSideMb = 2147483647000\n"
            + "maxFluidTotalRateMb = 12884901882000\n"
            + "\n"
            + "[transport_rates]\n"
            + "# Maximum ITEM rate per source slot per transfer (Transport Node).\n"
            + "maxItemRate = 64\n"
            + "# Maximum FLUID rate per source tank per transfer, in mB (Transport Node).\n"
            + "maxFluidRate = 100000\n"
            + "# Maximum ENERGY rate per source per transfer, in FE (Transport Node).\n"
            + "# ENERGY transfer is unavailable on 1.16.5 (no Fabric energy API).\n"
            + "maxEnergyRate = 100000\n"
            + "\n"
            + "[governance]\n"
            + "# If true, only permission level 2 (OP) players may open the generator GUI.\n"
            + "requireOp = false\n"
            + "# Dedicated servers must explicitly enable this before generators produce infinite resources.\n"
            + "dedicatedServerInfinite = false\n"
            + "# Dimensions where infinite output is forbidden, e.g. \"minecraft:overworld\".\n"
            + "dimensionBlacklist = []\n"
            + "# If non-empty, only these dimensions allow infinite output.\n"
            + "dimensionWhitelist = []\n"
            + "# Write governance actions to logs/infwhat-audit.log.\n"
            + "auditEnabled = true\n"
            + "# Remove Infinity What recipes from the server recipe manager.\n"
            + "disableRecipes = false\n"
            + "\n"
            + "[item_filter]\n"
            + "# BLACKLIST: listed item ids can never be inserted.\n"
            + "# WHITELIST: only listed item ids can be inserted.\n"
            + "mode = \"BLACKLIST\"\n"
            + "# Item ids (e.g. \"minecraft:diamond\") the mode above applies to.\n"
            + "list = []\n"
            + "\n"
            + "[fluid_filter]\n"
            + "# BLACKLIST: listed fluid ids can never be inserted.\n"
            + "# WHITELIST: only listed fluid ids can be inserted.\n"
            + "mode = \"BLACKLIST\"\n"
            + "# Fluid ids (e.g. \"minecraft:water\") the mode above applies to.\n"
            + "list = []\n";

    private static final Pattern QUOTED = Pattern.compile("\"([^\"]*)\"");

    private static boolean enableInfiniteSource = true;
    private static int finiteTankCapacity = DEFAULT_FINITE_CAPACITY;
    private static long maxItemRatePerSide = DEFAULT_MAX_ITEM_RATE_PER_SIDE;
    private static long maxItemTotalRate = DEFAULT_MAX_ITEM_TOTAL_RATE;
    private static long maxFluidRatePerSideMb = DEFAULT_MAX_FLUID_RATE_PER_SIDE_MB;
    private static long maxFluidTotalRateMb = DEFAULT_MAX_FLUID_TOTAL_RATE_MB;
    private static int maxTransportItemRate = DEFAULT_MAX_TRANSPORT_ITEM_RATE;
    private static int maxTransportFluidRate = DEFAULT_MAX_TRANSPORT_FLUID_RATE;
    private static int maxTransportEnergyRate = DEFAULT_MAX_TRANSPORT_ENERGY_RATE;
    private static boolean requireOp = false;
    private static boolean dedicatedServerInfinite = false;
    private static List<String> dimensionBlacklist = Collections.emptyList();
    private static List<String> dimensionWhitelist = Collections.emptyList();
    private static boolean auditEnabled = true;
    private static boolean disableRecipes = false;
    private static FilterMode itemFilterMode = FilterMode.BLACKLIST;
    private static List<String> itemFilterList = Collections.emptyList();
    private static FilterMode fluidFilterMode = FilterMode.BLACKLIST;
    private static List<String> fluidFilterList = Collections.emptyList();

    public static boolean infiniteEnabled() {
        return enableInfiniteSource;
    }

    public static int finiteCapacity() {
        return finiteTankCapacity;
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

    public static List<? extends String> dimensionBlacklist() {
        return dimensionBlacklist;
    }

    public static List<? extends String> dimensionWhitelist() {
        return dimensionWhitelist;
    }

    public static boolean auditEnabled() {
        return auditEnabled;
    }

    public static boolean disableRecipes() {
        return disableRecipes;
    }

    /** Whether the given item id may be inserted into the item generator. */
    public static boolean isItemAllowed(ResourceLocation itemId) {
        return isAllowed(itemFilterMode, itemFilterList, itemId);
    }

    /** Whether the given fluid id may be inserted into the fluid generator. */
    public static boolean isFluidAllowed(ResourceLocation fluidId) {
        return isAllowed(fluidFilterMode, fluidFilterList, fluidId);
    }

    private static boolean isAllowed(FilterMode mode, List<String> list, ResourceLocation id) {
        if (id == null) {
            return true;
        }
        boolean listed = list.contains(id.toString());
        return mode == FilterMode.BLACKLIST ? !listed : listed;
    }

    public static void load() {
        Path path = FabricLoader.getInstance().getConfigDir().resolve(FILE_NAME);
        try {
            if (!Files.exists(path)) {
                Files.createDirectories(path.getParent());
                Files.write(path, DEFAULT_FILE.getBytes(StandardCharsets.UTF_8));
            }
            parse(Files.readAllLines(path, StandardCharsets.UTF_8));
        } catch (IOException | RuntimeException exception) {
            InfinityWhat.LOGGER.warn("Infinity What: failed to read {}, using defaults", path, exception);
        }
    }

    private static void parse(List<String> lines) {
        String section = "";
        for (int index = 0; index < lines.size(); index++) {
            String line = stripComment(lines.get(index)).trim();
            if (line.isEmpty()) {
                continue;
            }
            if (line.startsWith("[") && line.endsWith("]")) {
                section = line.substring(1, line.length() - 1).trim().toLowerCase(Locale.ROOT);
                continue;
            }
            int equals = line.indexOf('=');
            if (equals < 0) {
                continue;
            }
            String key = normalize(line.substring(0, equals));
            String value = line.substring(equals + 1).trim();
            if (value.startsWith("[")) {
                // 多行数组：括号未闭合时继续拼接后续行。
                StringBuilder array = new StringBuilder(value);
                while (bracketDepth(array.toString()) > 0 && index + 1 < lines.size()) {
                    array.append(' ').append(stripComment(lines.get(++index)).trim());
                }
                value = array.toString();
            }
            apply(section, key, value);
        }
    }

    private static void apply(String section, String key, String value) {
        if ("balance".equals(section)) {
            if (key.equals("enableinfinitesource")) {
                enableInfiniteSource = parseBoolean(value, true);
            } else if (key.equals("finitetankcapacity")) {
                finiteTankCapacity = parseCapacity(value);
            }
        } else if ("limits".equals(section)) {
            if (key.equals("maxitemrateperside")) {
                maxItemRatePerSide = parsePositiveLong(value, DEFAULT_MAX_ITEM_RATE_PER_SIDE);
            } else if (key.equals("maxitemtotalrate")) {
                maxItemTotalRate = parsePositiveLong(value, DEFAULT_MAX_ITEM_TOTAL_RATE);
            } else if (key.equals("maxfluidratepersidemb")) {
                maxFluidRatePerSideMb = parsePositiveLong(value,
                        DEFAULT_MAX_FLUID_RATE_PER_SIDE_MB);
            } else if (key.equals("maxfluidtotalratemb")) {
                maxFluidTotalRateMb = parsePositiveLong(value,
                        DEFAULT_MAX_FLUID_TOTAL_RATE_MB);
            }
        } else if ("transport_rates".equals(section)) {
            if (key.equals("maxitemrate")) {
                maxTransportItemRate = parseTransportRate(value, DEFAULT_MAX_TRANSPORT_ITEM_RATE);
            } else if (key.equals("maxfluidrate")) {
                maxTransportFluidRate = parseTransportRate(value, DEFAULT_MAX_TRANSPORT_FLUID_RATE);
            } else if (key.equals("maxenergyrate")) {
                maxTransportEnergyRate = parseTransportRate(value, DEFAULT_MAX_TRANSPORT_ENERGY_RATE);
            }
        } else if ("governance".equals(section)) {
            if (key.equals("requireop")) {
                requireOp = parseBoolean(value, false);
            } else if (key.equals("dedicatedserverinfinite")) {
                dedicatedServerInfinite = parseBoolean(value, false);
            } else if (key.equals("auditenabled")) {
                auditEnabled = parseBoolean(value, true);
            } else if (key.equals("disablerecipes")) {
                disableRecipes = parseBoolean(value, false);
            } else if (key.equals("dimensionblacklist")) {
                dimensionBlacklist = parseList(value);
            } else if (key.equals("dimensionwhitelist")) {
                dimensionWhitelist = parseList(value);
            }
        } else if ("item_filter".equals(section)) {
            if (key.equals("mode")) {
                itemFilterMode = parseMode(value, FilterMode.BLACKLIST);
            } else if (key.equals("list")) {
                itemFilterList = parseList(value);
            }
        } else if ("fluid_filter".equals(section)) {
            if (key.equals("mode")) {
                fluidFilterMode = parseMode(value, FilterMode.BLACKLIST);
            } else if (key.equals("list")) {
                fluidFilterList = parseList(value);
            }
        }
    }

    private static String normalize(String key) {
        return key.trim().replace("_", "").toLowerCase(Locale.ROOT);
    }

    private static boolean parseBoolean(String value, boolean fallback) {
        if (value.equalsIgnoreCase("true")) {
            return true;
        }
        if (value.equalsIgnoreCase("false")) {
            return false;
        }
        return fallback;
    }

    private static int parseCapacity(String value) {
        try {
            int parsed = Integer.parseInt(value.trim());
            return parsed >= 1 ? parsed : DEFAULT_FINITE_CAPACITY;
        } catch (NumberFormatException exception) {
            return DEFAULT_FINITE_CAPACITY;
        }
    }

    private static long parsePositiveLong(String value, long fallback) {
        try {
            long parsed = Long.parseLong(value.trim());
            return parsed >= 1L ? parsed : fallback;
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static int parseTransportRate(String value, int fallback) {
        try {
            long parsed = Long.parseLong(value.trim());
            if (parsed < 1L) {
                return fallback;
            }
            return (int) Math.min(Integer.MAX_VALUE, parsed);
        } catch (NumberFormatException exception) {
            return fallback;
        }
    }

    private static FilterMode parseMode(String value, FilterMode fallback) {
        String normalized = value.trim().replace("\"", "").toUpperCase(Locale.ROOT);
        if (normalized.equals("BLACKLIST")) {
            return FilterMode.BLACKLIST;
        }
        if (normalized.equals("WHITELIST")) {
            return FilterMode.WHITELIST;
        }
        return fallback;
    }

    private static List<String> parseList(String value) {
        List<String> result = new ArrayList<>();
        Matcher matcher = QUOTED.matcher(value);
        while (matcher.find()) {
            String id = matcher.group(1).trim();
            if (id.contains(":")) {
                result.add(id);
            }
        }
        return Collections.unmodifiableList(result);
    }

    /** 去掉引号之外的行内注释。 */
    private static String stripComment(String line) {
        boolean quoted = false;
        for (int index = 0; index < line.length(); index++) {
            char character = line.charAt(index);
            if (character == '"') {
                quoted = !quoted;
            } else if (character == '#' && !quoted) {
                return line.substring(0, index);
            }
        }
        return line;
    }

    private static int bracketDepth(String value) {
        int depth = 0;
        boolean quoted = false;
        for (int index = 0; index < value.length(); index++) {
            char character = value.charAt(index);
            if (character == '"') {
                quoted = !quoted;
            } else if (!quoted && character == '[') {
                depth++;
            } else if (!quoted && character == ']') {
                depth--;
            }
        }
        return depth;
    }

    private InfinityWhatConfig() {
    }
}
