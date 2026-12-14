package com.bandybus.infwhat.loot;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLiving;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Version shim for the Loot Studio. 1.9-1.10 identify entities by the legacy string
 * name ({@code "Zombie"}) and create them through {@link EntityList#createEntityByName}.
 */
final class LootStudioCompat {

    private LootStudioCompat() {
    }

    /** A world usable for instantiating entities, on both the server and the client. */
    static World currentWorld() {
        WorldServer serverWorld = DimensionManager.getWorld(0);
        if (serverWorld != null) {
            return serverWorld;
        }
        try {
            Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
            Object instance = minecraft.getMethod("getMinecraft").invoke(null);
            try {
                return (World) minecraft.getField("theWorld").get(instance);
            } catch (NoSuchFieldException ignored) {
                return (World) minecraft.getField("world").get(instance);
            }
        } catch (Throwable ignored) {
            return null;
        }
    }

    static List<String> livingEntityNames() {
        List<String> result = new ArrayList<String>();
        World world = currentWorld();
        List<String> names = EntityList.getEntityNameList();
        if (names == null) {
            return result;
        }
        for (String name : names) {
            Entity entity = createEntity(name, world);
            if (!(entity instanceof EntityLivingBase)) {
                continue;
            }
            if (entity instanceof EntityArmorStand || entity instanceof EntityPlayer) {
                continue;
            }
            result.add(name);
        }
        Collections.sort(result);
        return result;
    }

    static Entity createEntity(String name, World world) {
        try {
            return EntityList.createEntityByName(name, world);
        } catch (RuntimeException error) {
            return null;
        }
    }

    static String entityId(Entity entity) {
        return EntityList.getEntityString(entity);
    }

    static ResourceLocation defaultLootTable(String name) {
        Entity entity = createEntity(name, currentWorld());
        if (!(entity instanceof EntityLiving)) {
            return null;
        }
        try {
            Method method = EntityLiving.class.getDeclaredMethod("getLootTable");
            method.setAccessible(true);
            Object value = method.invoke(entity);
            return value instanceof ResourceLocation ? (ResourceLocation) value : null;
        } catch (Exception error) {
            return null;
        }
    }

    /** Built-in table JSON from {@code /assets/<ns>/loot_tables/<path>.json}; null if absent. */
    static String readSourceJson(ResourceLocation tableId) {
        String path = "/assets/" + tableId.getResourceDomain() + "/loot_tables/"
                + tableId.getResourcePath() + ".json";
        java.net.URL url = LootStudioCompat.class.getResource(path);
        if (url == null) {
            return null;
        }
        try (InputStream in = url.openStream()) {
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) != -1) {
                out.write(buffer, 0, read);
            }
            return new String(out.toByteArray(), StandardCharsets.UTF_8);
        } catch (IOException error) {
            return null;
        }
    }

    static void reloadLootTables() {
        WorldServer[] worlds = DimensionManager.getWorlds();
        if (worlds == null) {
            return;
        }
        for (WorldServer world : worlds) {
            if (world != null && world.getLootTableManager() != null) {
                world.getLootTableManager().reloadLootTables();
            }
        }
    }

    static boolean hasLootTables() {
        return true;
    }
}
