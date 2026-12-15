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
import java.util.Locale;

/**
 * Version shim for the Loot Studio. 1.9-1.10 identify entities by the legacy string
 * name ({@code "Zombie"}) and create them through {@link EntityList#createEntityByName}.
 */
final class LootStudioCompat {

    private LootStudioCompat() {
    }

    /** The server overworld; client previews get their world from the client proxy hook. */
    static World currentWorld() {
        return DimensionManager.getWorld(0);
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
        ResourceLocation fallback = new ResourceLocation("minecraft",
                "entities/" + snakeCase(name));
        Entity entity = createEntity(name, currentWorld());
        if (!(entity instanceof EntityLiving)) {
            return fallback;
        }
        try {
            Method method = null;
            // "getLootTable" is the MCP name (development); production jars are SRG-named.
            for (String candidate : new String[]{"getLootTable", "func_184647_J"}) {
                try {
                    method = EntityLiving.class.getDeclaredMethod(candidate);
                    break;
                } catch (NoSuchMethodException ignored) {
                    // Try the next name.
                }
            }
            if (method == null) {
                return fallback;
            }
            method.setAccessible(true);
            Object value = method.invoke(entity);
            if (value instanceof ResourceLocation) {
                ResourceLocation table = (ResourceLocation) value;
                if (!"minecraft:empty".equals(table.toString())) {
                    return table;
                }
            }
            return fallback;
        } catch (Exception error) {
            return fallback;
        }
    }

    private static String snakeCase(String name) {
        if (name == null) {
            return "";
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c) && i > 0) {
                out.append('_');
            }
            out.append(Character.toLowerCase(c));
        }
        return out.toString();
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
