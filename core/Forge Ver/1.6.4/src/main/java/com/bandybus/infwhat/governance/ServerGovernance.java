package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ChatMessageComponent;
import net.minecraft.world.World;

import java.util.ArrayList;
import java.util.List;

/**
 * Server-side rules for the Infinity generators and Loot Studio (2.3.0 Server Governance).
 *
 * <p>1.6.4 has no dimension registry names or capabilities, so a dimension is matched by its
 * numeric id (0 / -1 / 1 / modded ids) and by the vanilla aliases overworld, the_nether and
 * the_end (optionally prefixed with {@code minecraft:}).</p>
 */
public final class ServerGovernance {

    private static volatile boolean forceOff;

    private ServerGovernance() {
    }

    /** Permission gate used by generator GUIs and Loot Studio. */
    public static boolean canUse(EntityPlayer player) {
        if (!requireOp()) {
            return true;
        }
        return player == null || player.canCommandSenderUseCommand(2, "");
    }

    public static boolean isForceOff() {
        return forceOff;
    }

    public static boolean toggleForceOff() {
        forceOff = !forceOff;
        return forceOff;
    }

    public static boolean requireOp() {
        return InfinityWhatConfig.governanceRequireOp();
    }

    public static boolean dedicatedServerInfinite() {
        return InfinityWhatConfig.dedicatedServerInfinite();
    }

    public static boolean auditEnabled() {
        return InfinityWhatConfig.auditEnabled();
    }

    public static boolean disableRecipes() {
        return InfinityWhatConfig.disableRecipes();
    }

    public static List<String> dimensionBlacklist() {
        return InfinityWhatConfig.dimensionBlacklist();
    }

    public static List<String> dimensionWhitelist() {
        return InfinityWhatConfig.dimensionWhitelist();
    }

    /** True when the world's dimension passes the whitelist and is not blacklisted. */
    public static boolean isDimensionAllowed(World world) {
        if (world == null || world.provider == null) {
            return true;
        }
        int id = world.provider.dimensionId;
        List<String> aliases = dimensionAliases(id);

        List<String> whitelist = dimensionWhitelist();
        if (whitelist != null && !whitelist.isEmpty() && !matches(whitelist, aliases)) {
            return false;
        }
        List<String> blacklist = dimensionBlacklist();
        return blacklist == null || !matches(blacklist, aliases);
    }

    /** Master gate for infinite output: forceOff, global switch, dedicated server, dimension. */
    public static boolean isInfiniteAllowed(World world) {
        if (forceOff) {
            return false;
        }
        if (!InfinityWhatConfig.infiniteEnabled()) {
            return false;
        }
        MinecraftServer server = MinecraftServer.getServer();
        if (server != null && server.isDedicatedServer() && !dedicatedServerInfinite()) {
            return false;
        }
        return isDimensionAllowed(world);
    }

    /** Reloads config/infwhat.cfg and re-applies the governance values. */
    public static boolean reload(MinecraftServer server) {
        if (server == null) {
            return false;
        }
        boolean ok = InfinityWhatConfig.reload();
        if (ok) {
            RecipeGovernance.apply(server);
            InfinityWhat.LOGGER.info("Infinity What: governance config reloaded");
        } else {
            InfinityWhat.LOGGER.warning("Infinity What: failed to reload governance config");
        }
        return ok;
    }

    /** Tells a player why a generator/Loot Studio GUI was denied. */
    public static void notifyDenied(EntityPlayer player) {
        if (player != null) {
            player.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey(
                    "message.infwhat.governance.requires_op"));
        }
    }

    /** Tells a player why the current dimension blocks infinite output. */
    public static void notifyDimensionDenied(EntityPlayer player) {
        if (player != null) {
            player.sendChatToPlayer(ChatMessageComponent.createFromTranslationKey(
                    "message.infwhat.governance.dimension_denied"));
        }
    }

    private static boolean matches(List<String> configured, List<String> aliases) {
        for (String entry : configured) {
            if (entry == null) {
                continue;
            }
            String normalized = entry.trim().toLowerCase();
            if (normalized.startsWith("minecraft:")) {
                normalized = normalized.substring("minecraft:".length());
            }
            if (aliases.contains(normalized)) {
                return true;
            }
        }
        return false;
    }

    private static List<String> dimensionAliases(int id) {
        List<String> aliases = new ArrayList<String>();
        aliases.add(Integer.toString(id));
        if (id == 0) {
            aliases.add("overworld");
        } else if (id == -1) {
            aliases.add("the_nether");
            aliases.add("nether");
        } else if (id == 1) {
            aliases.add("the_end");
            aliases.add("end");
        }
        return aliases;
    }
}
