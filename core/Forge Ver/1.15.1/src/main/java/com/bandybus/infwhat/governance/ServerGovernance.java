package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Server-side rules for the Infinity generators. */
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

    public static boolean canUse(PlayerEntity player) {
        return !requireOp() || player == null || player.hasPermissions(2);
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

    public static List<? extends String> dimensionBlacklist() {
        List<String> value = blacklistOverride;
        return value != null ? value : InfinityWhatConfig.dimensionBlacklist();
    }

    public static List<? extends String> dimensionWhitelist() {
        List<String> value = whitelistOverride;
        return value != null ? value : InfinityWhatConfig.dimensionWhitelist();
    }

    public static boolean isDimensionAllowed(World world) {
        if (world == null) {
            return true;
        }
        ResourceLocation id = com.bandybus.infwhat.util.Compat.dimensionId(world);
        String key = id.toString();

        List<? extends String> whitelist = dimensionWhitelist();
        if (whitelist != null && !whitelist.isEmpty() && !whitelist.contains(key)) {
            return false;
        }

        List<? extends String> blacklist = dimensionBlacklist();
        return blacklist == null || !blacklist.contains(key);
    }

    public static boolean isInfiniteAllowed(World world) {
        if (forceOff) {
            return false;
        }
        if (!InfinityWhatConfig.infiniteEnabled()) {
            return false;
        }
        if (world != null && world.getServer() != null
                && world.getServer().isDedicatedServer()
                && !dedicatedServerInfinite()) {
            return false;
        }
        return isDimensionAllowed(world);
    }

    public static boolean reload(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        Path file = server.getServerDirectory().toPath().resolve("config").resolve("infwhat.toml");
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
            String section = "";

            for (String raw : lines) {
                String line = raw.trim();
                if (line.isEmpty() || line.startsWith("#")) {
                    continue;
                }
                if (line.startsWith("[") && line.endsWith("]")) {
                    section = line.substring(1, line.length() - 1).trim();
                    continue;
                }
                if (!"governance".equals(section)) {
                    continue;
                }
                int eq = line.indexOf('=');
                if (eq < 0) {
                    continue;
                }
                String key = line.substring(0, eq).trim();
                String value = line.substring(eq + 1).trim();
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
            String item = part.trim();
            if (item.length() >= 2
                    && ((item.startsWith("\"") && item.endsWith("\""))
                    || (item.startsWith("'") && item.endsWith("'")))) {
                item = item.substring(1, item.length() - 1);
            }
            if (!item.isEmpty()) {
                result.add(item);
            }
        }
        return result;
    }
}
