package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Server-side rules for the Infinity generators (1.12/1.12.1/1.12.2 port). */
public final class ServerGovernance {

    private static volatile boolean forceOff;
    private static volatile Boolean requireOpOverride;
    private static volatile Boolean dedicatedInfiniteOverride;
    private static volatile Boolean auditOverride;
    private static volatile Boolean disableRecipesOverride;
    private static volatile List<String> blacklistOverride;
    private static volatile List<String> whitelistOverride;

    private ServerGovernance() {
    }

    public static boolean canUse(EntityPlayer player) {
        return !requireOp() || player == null || player.canUseCommand(2, "");
    }

    public static boolean isForceOff() {
        return forceOff;
    }

    public static boolean toggleForceOff() {
        forceOff = !forceOff;
        return forceOff;
    }

    public static boolean requireOp() {
        Boolean value = requireOpOverride;
        return value != null ? value : InfinityWhatConfig.requireOp();
    }

    public static boolean dedicatedServerInfinite() {
        Boolean value = dedicatedInfiniteOverride;
        return value != null ? value : InfinityWhatConfig.dedicatedServerInfinite();
    }

    public static boolean auditEnabled() {
        Boolean value = auditOverride;
        return value != null ? value : InfinityWhatConfig.auditEnabled();
    }

    public static boolean disableRecipes() {
        Boolean value = disableRecipesOverride;
        return value != null ? value : InfinityWhatConfig.disableRecipes();
    }

    public static List<String> dimensionBlacklist() {
        return blacklistOverride != null ? blacklistOverride : InfinityWhatConfig.dimensionBlacklist();
    }

    public static List<String> dimensionWhitelist() {
        return whitelistOverride != null ? whitelistOverride : InfinityWhatConfig.dimensionWhitelist();
    }

    /**
     * 1.12 identifies dimensions by an integer id instead of a ResourceLocation. The vanilla
     * dimensions accept both the modern {@code minecraft:overworld} form and the bare name; any
     * dimension also accepts its numeric id ({@code "0"}, {@code "-1"}, modded ids, ...).
     */
    public static boolean isDimensionAllowed(World world) {
        if (world == null) {
            return true;
        }
        List<String> keys = dimensionKeys(world.provider.getDimension());

        List<String> whitelist = dimensionWhitelist();
        if (whitelist != null && !whitelist.isEmpty()) {
            boolean found = false;
            for (String key : keys) {
                if (whitelist.contains(key)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                return false;
            }
        }

        List<String> blacklist = dimensionBlacklist();
        if (blacklist != null && !blacklist.isEmpty()) {
            for (String key : keys) {
                if (blacklist.contains(key)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static List<String> dimensionKeys(int dimension) {
        List<String> keys = new ArrayList<String>();
        keys.add(Integer.toString(dimension));
        // Only the canonical vanilla ids get their name aliases. Modded dimensions that reuse
        // DimensionType.OVERWORLD keep their numeric id as the unambiguous key.
        if (dimension == 0) {
            keys.add("minecraft:overworld");
            keys.add("overworld");
        } else if (dimension == -1) {
            keys.add("minecraft:the_nether");
            keys.add("the_nether");
            keys.add("minecraft:nether");
            keys.add("nether");
        } else if (dimension == 1) {
            keys.add("minecraft:the_end");
            keys.add("the_end");
        }
        return keys;
    }

    public static boolean isInfiniteAllowed(World world) {
        if (forceOff) {
            return false;
        }
        if (!InfinityWhatConfig.infiniteEnabled()) {
            return false;
        }
        if (world != null && world.getMinecraftServer() != null
                && world.getMinecraftServer().isDedicatedServer()
                && !dedicatedServerInfinite()) {
            return false;
        }
        return isDimensionAllowed(world);
    }

    /**
     * Re-reads the {@code governance} category from {@code config/infwhat.cfg}. Forge's 1.12
     * Configuration keeps the values in static fields and has no reload hook, so the same
     * override layer as the modern release is used instead of mutating the Configuration.
     */
    public static boolean reload(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        Path file = server.getDataDirectory().toPath().resolve("config").resolve("infwhat.cfg");
        if (!Files.isRegularFile(file)) {
            return false;
        }
        try {
            List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
            Boolean requireOp = null;
            Boolean dedicated = null;
            Boolean audit = null;
            Boolean recipes = null;
            List<String> blacklist = null;
            List<String> whitelist = null;
            boolean inGovernance = false;
            String listKey = null;
            List<String> listValues = null;

            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (!inGovernance) {
                    if (line.equals("governance {") || line.startsWith("governance {")
                            || line.equals("[governance]")) {
                        inGovernance = true;
                    }
                    continue;
                }
                if (line.startsWith("[")) {
                    // Older Configuration format: a new [category] ends this section.
                    if (listKey != null) {
                        if ("dimensionBlacklist".equals(listKey)) {
                            blacklist = listValues;
                        } else if ("dimensionWhitelist".equals(listKey)) {
                            whitelist = listValues;
                        }
                        listKey = null;
                        listValues = null;
                    }
                    inGovernance = false;
                    continue;
                }
                if (line.equals("}")) {
                    if (listKey != null) {
                        if ("dimensionBlacklist".equals(listKey)) {
                            blacklist = listValues;
                        } else if ("dimensionWhitelist".equals(listKey)) {
                            whitelist = listValues;
                        }
                        listKey = null;
                        listValues = null;
                    }
                    inGovernance = false;
                    continue;
                }
                if (listKey != null) {
                    if (line.equals(">")) {
                        if ("dimensionBlacklist".equals(listKey)) {
                            blacklist = listValues;
                        } else if ("dimensionWhitelist".equals(listKey)) {
                            whitelist = listValues;
                        }
                        listKey = null;
                        listValues = null;
                    } else {
                        String item = stripQuotes(line);
                        if (!item.isEmpty()) {
                            listValues.add(item);
                        }
                    }
                    continue;
                }
                if (line.endsWith(" <")) {
                    String key = stripTypePrefix(line.substring(0, line.length() - 2).trim());
                    if ("dimensionBlacklist".equals(key) || "dimensionWhitelist".equals(key)) {
                        listKey = key;
                        listValues = new ArrayList<String>();
                    }
                    continue;
                }
                String withoutType = stripTypePrefix(line);
                int eq = withoutType.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String key = withoutType.substring(0, eq).trim();
                String value = stripQuotes(withoutType.substring(eq + 1).trim());
                if ("requireOp".equals(key)) {
                    requireOp = Boolean.valueOf(Boolean.parseBoolean(value));
                } else if ("dedicatedServerInfinite".equals(key)) {
                    dedicated = Boolean.valueOf(Boolean.parseBoolean(value));
                } else if ("auditEnabled".equals(key)) {
                    audit = Boolean.valueOf(Boolean.parseBoolean(value));
                } else if ("disableRecipes".equals(key)) {
                    recipes = Boolean.valueOf(Boolean.parseBoolean(value));
                } else if ("dimensionBlacklist".equals(key)) {
                    blacklist = parseList(value);
                } else if ("dimensionWhitelist".equals(key)) {
                    whitelist = parseList(value);
                }
            }
            if (listKey != null) {
                if ("dimensionBlacklist".equals(listKey)) {
                    blacklist = listValues;
                } else if ("dimensionWhitelist".equals(listKey)) {
                    whitelist = listValues;
                }
            }

            if (requireOp != null) {
                requireOpOverride = requireOp;
            }
            if (dedicated != null) {
                dedicatedInfiniteOverride = dedicated;
            }
            if (audit != null) {
                auditOverride = audit;
            }
            if (recipes != null) {
                disableRecipesOverride = recipes;
            }
            if (blacklist != null) {
                blacklistOverride = blacklist;
            }
            if (whitelist != null) {
                whitelistOverride = whitelist;
            }
            InfinityWhat.LOGGER.info("Infinity What: governance config reloaded from {}", file);
            return true;
        } catch (IOException | RuntimeException error) {
            InfinityWhat.LOGGER.warn("Infinity What: failed to reload governance config", error);
            return false;
        }
    }

    private static String stripTypePrefix(String value) {
        if (value.length() >= 2 && value.charAt(1) == ':' && Character.isLetter(value.charAt(0))) {
            return value.substring(2).trim();
        }
        return value;
    }

    private static String stripQuotes(String value) {
        if (value.length() >= 2 && ((value.startsWith("\"") && value.endsWith("\""))
                || (value.startsWith("'") && value.endsWith("'")))) {
            return value.substring(1, value.length() - 1);
        }
        return value;
    }

    private static List<String> parseList(String value) {
        int start = value.indexOf('[');
        int end = value.lastIndexOf(']');
        if (start < 0 || end <= start) {
            return Collections.emptyList();
        }
        String body = value.substring(start + 1, end).trim();
        if (body.isEmpty()) {
            return Collections.emptyList();
        }
        List<String> result = new ArrayList<String>();
        for (String part : body.split(",")) {
            String item = stripQuotes(part.trim());
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }
}
