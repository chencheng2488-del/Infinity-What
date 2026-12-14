package com.bandybus.infwhat.loot;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.item.EntityArmorStand;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.util.ResourceLocation;
import net.minecraft.world.World;
import net.minecraft.world.WorldServer;
import net.minecraftforge.common.DimensionManager;

import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Version shim for the Loot Studio on 1.8.x. These releases have no vanilla loot-table
 * system at all: the table id is derived from the entity registry name and the override
 * files are evaluated by {@link LootStudioDropEngine}.
 */
final class LootStudioCompat {

    private LootStudioCompat() {
    }

    static World currentWorld() {
        WorldServer serverWorld = DimensionManager.getWorld(0);
        if (serverWorld != null) {
            return serverWorld;
        }
        try {
            Class<?> minecraft = Class.forName("net.minecraft.client.Minecraft");
            Object instance = minecraft.getMethod("getMinecraft").invoke(null);
            return (World) minecraft.getField("theWorld").get(instance);
        } catch (Throwable ignored) {
            return null;
        }
    }

    static List<String> livingEntityNames() {
        List<String> result = new ArrayList<String>();
        // 1.8 exposes raw collections here, so read them without generics.
        List<?> names = EntityList.getEntityNameList();
        for (Object raw : names) {
            String name = String.valueOf(raw);
            Object mapped = EntityList.stringToClassMapping.get(name);
            if (!(mapped instanceof Class)) {
                continue;
            }
            Class<?> clazz = (Class<?>) mapped;
            if (Modifier.isAbstract(clazz.getModifiers())) {
                continue;
            }
            if (!EntityLivingBase.class.isAssignableFrom(clazz)) {
                continue;
            }
            if (EntityArmorStand.class.isAssignableFrom(clazz)
                    || EntityPlayer.class.isAssignableFrom(clazz)) {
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

    /** 1.8 has no loot tables; the override table id is derived from the entity name. */
    static ResourceLocation defaultLootTable(String name) {
        if (name == null || name.isEmpty()) {
            return null;
        }
        return new ResourceLocation("minecraft", "entities/" + name.toLowerCase(Locale.ROOT));
    }

    /** No built-in loot-table JSON exists before 1.9. */
    static String readSourceJson(ResourceLocation tableId) {
        return null;
    }

    /** The 1.8 drop engine reads the override files on each death; nothing to reload. */
    static void reloadLootTables() {
    }

    static boolean hasLootTables() {
        return false;
    }
}
