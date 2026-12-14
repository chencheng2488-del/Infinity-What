package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.World;

import java.util.List;

/** Server-side rules for the Infinity generators. */
public final class ServerGovernance {

    private static volatile boolean forceOff;

    private ServerGovernance() {
    }

    public static boolean canUse(EntityPlayer player) {
        if (!requireOp()) {
            return true;
        }
        return player instanceof EntityPlayerMP && ((EntityPlayerMP) player).canCommandSenderUseCommand(2, "");
    }

    public static boolean isForceOff() {
        return forceOff;
    }

    public static boolean toggleForceOff() {
        forceOff = !forceOff;
        return forceOff;
    }

    public static boolean requireOp() {
        return InfinityWhatConfig.requireOp();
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

    public static boolean isDimensionAllowed(World world) {
        if (world == null) {
            return true;
        }
        int dimension = world.provider.getDimension();
        String key = dimensionKey(dimension);

        List<String> whitelist = dimensionWhitelist();
        if (whitelist != null && !whitelist.isEmpty() && !matches(whitelist, dimension, key)) {
            return false;
        }

        List<String> blacklist = dimensionBlacklist();
        return blacklist == null || !matches(blacklist, dimension, key);
    }

    public static boolean isInfiniteAllowed(World world) {
        if (forceOff) {
            return false;
        }
        if (!InfinityWhatConfig.infiniteEnabled()) {
            return false;
        }
        MinecraftServer server = world == null ? null : world.getMinecraftServer();
        if (server != null && server.isDedicatedServer() && !dedicatedServerInfinite()) {
            return false;
        }
        return isDimensionAllowed(world);
    }

    /** Re-reads the config and re-applies the recipe lock-down. */
    public static boolean reload(MinecraftServer server) {
        boolean ok = InfinityWhatConfig.reload();
        RecipeGovernance.apply(server);
        return ok;
    }

    private static String dimensionKey(int id) {
        switch (id) {
            case 0:
                return "minecraft:overworld";
            case -1:
                return "minecraft:the_nether";
            case 1:
                return "minecraft:the_end";
            default:
                return "dimension:" + id;
        }
    }

    private static boolean matches(List<String> values, int id, String key) {
        String numeric = String.valueOf(id);
        String bare = key.startsWith("minecraft:") ? key.substring(10) : key;
        for (String value : values) {
            if (value == null) {
                continue;
            }
            String trimmed = value.trim();
            if (trimmed.equals(key) || trimmed.equals(bare) || trimmed.equals(numeric)
                    || trimmed.equals("dimension:" + id)) {
                return true;
            }
        }
        return false;
    }
}
