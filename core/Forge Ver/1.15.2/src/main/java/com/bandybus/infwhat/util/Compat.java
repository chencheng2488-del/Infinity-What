package com.bandybus.infwhat.util;

import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.dimension.DimensionType;

import java.nio.file.Path;

/** Small 1.15 API compatibility shims shared by the ported 2.3 features. */
public final class Compat {
    private Compat() {
    }

    public static ResourceLocation dimensionId(World world) {
        if (world == null) {
            return null;
        }
        return DimensionType.getName(world.getDimension().getType());
    }

    public static Path worldDirectory(MinecraftServer server) {
        return server.getStorageSource().getBaseDir().resolve(server.getLevelIdName());
    }
}
