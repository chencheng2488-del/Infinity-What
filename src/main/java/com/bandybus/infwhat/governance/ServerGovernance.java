package com.bandybus.infwhat.governance;

import net.minecraft.server.permissions.Permissions;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

import org.jetbrains.annotations.Nullable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Server-side rules for the Infinity generators.
 *
 * <p>Values come from the TOML config, but {@code /infwhat reload} can load them from disk
 * without restarting the server. The override fields are intentionally volatile: the reload
 * command runs on the server thread and gameplay reads them from the same thread.</p>
 */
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

    public static boolean canUse(Player player) {
        return !requireOp() || player == null || player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER);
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

    public static boolean isDimensionAllowed(Level level) {
        if (level == null) {
            return true;
        }
        Identifier id = level.dimension().identifier();
        String key = id.toString();

        List<? extends String> whitelist = dimensionWhitelist();
        if (whitelist != null && !whitelist.isEmpty() && !whitelist.contains(key)) {
            return false;
        }

        List<? extends String> blacklist = dimensionBlacklist();
        return blacklist == null || !blacklist.contains(key);
    }

    public static boolean isInfiniteAllowed(Level level) {
        if (forceOff) {
            return false;
        }
        if (!InfinityWhatConfig.infiniteEnabled()) {
            return false;
        }
        if (level != null && level.getServer() != null
                && level.getServer().isDedicatedServer()
                && !dedicatedServerInfinite()) {
            return false;
        }
        return isDimensionAllowed(level);
    }

    /**
     * Re-read the governance section of the TOML file. Returns false when the file is missing
     * or cannot be parsed; in that case the previous values stay active.
     */
    public static boolean reload(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        Path file = server.getServerDirectory().resolve("config").resolve("infwhat.toml");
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
            boolean sawGovernanceKey = false;
            boolean invalid = false;

            for (String raw : lines) {
                String line = stripComment(raw).trim();
                if (line.isEmpty()) {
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
                switch (key) {
                    case "requireOp" -> {
                        sawGovernanceKey = true;
                        Boolean parsed = strictBoolean(value);
                        if (parsed == null) invalid = true;
                        else requireOp = parsed;
                    }
                    case "dedicatedServerInfinite" -> {
                        sawGovernanceKey = true;
                        Boolean parsed = strictBoolean(value);
                        if (parsed == null) invalid = true;
                        else dedicated = parsed;
                    }
                    case "auditEnabled" -> {
                        sawGovernanceKey = true;
                        Boolean parsed = strictBoolean(value);
                        if (parsed == null) invalid = true;
                        else audit = parsed;
                    }
                    case "disableRecipes" -> {
                        sawGovernanceKey = true;
                        Boolean parsed = strictBoolean(value);
                        if (parsed == null) invalid = true;
                        else recipes = parsed;
                    }
                    case "dimensionBlacklist" -> {
                        sawGovernanceKey = true;
                        blacklist = parseList(value);
                    }
                    case "dimensionWhitelist" -> {
                        sawGovernanceKey = true;
                        whitelist = parseList(value);
                    }
                    default -> {
                    }
                }
            }

            if (invalid || !sawGovernanceKey) {
                InfinityWhat.LOGGER.warn(
                        "Infinity What: governance reload rejected for {} (invalid or missing keys)", file);
                return false;
            }
            requireOpOverride = requireOp;
            dedicatedInfiniteOverride = dedicated;
            auditOverride = audit;
            disableRecipesOverride = recipes;
            blacklistOverride = blacklist;
            whitelistOverride = whitelist;
            InfinityWhat.LOGGER.info("Infinity What: governance config reloaded from {}", file);
            return true;
        } catch (IOException | RuntimeException error) {
            InfinityWhat.LOGGER.warn("Infinity What: failed to reload governance config", error);
            return false;
        }
    }

    private static String stripComment(String line) {
        boolean inQuote = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') {
                inQuote = !inQuote;
            } else if (c == '#' && !inQuote) {
                return line.substring(0, i);
            }
        }
        return line;
    }

    @Nullable
    private static Boolean strictBoolean(String value) {
        if ("true".equalsIgnoreCase(value)) {
            return Boolean.TRUE;
        }
        if ("false".equalsIgnoreCase(value)) {
            return Boolean.FALSE;
        }
        return null;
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
        List<String> result = new ArrayList<>();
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
