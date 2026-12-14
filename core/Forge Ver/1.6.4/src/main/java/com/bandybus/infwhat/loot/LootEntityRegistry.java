package com.bandybus.infwhat.loot;

import net.minecraft.entity.EntityList;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Maps the legacy numeric entity registry of 1.7.10 to stable string ids.
 *
 * <p>1.7.10 has no namespaced entity registry. The public
 * {@code EntityList.getClassFromID} / {@code getStringFromID} methods are enumerated and the
 * class name (minus {@code Entity}) is converted to a modern snake_case id, so
 * {@code EntityPigZombie} becomes {@code zombie_pigman} and {@code EntityCreeper} becomes
 * {@code creeper}. The legacy registry name (from {@code getStringFromID}) is accepted as an
 * alias, as is a {@code minecraft:} prefix.</p>
 */
public final class LootEntityRegistry {

    private static final int MAX_ENTITY_ID = 4096;
    private static final Map<Class<?>, String> CLASS_TO_ID = new HashMap<Class<?>, String>();
    private static final Map<String, Class<?>> ID_TO_CLASS = new HashMap<String, Class<?>>();
    private static final Map<String, String> ALIAS_TO_ID = new HashMap<String, String>();
    private static boolean built;

    private LootEntityRegistry() {
    }

    private static synchronized void ensureBuilt() {
        if (built) {
            return;
        }
        built = true;
        for (int id = 0; id < MAX_ENTITY_ID; id++) {
            Class<?> type;
            String legacy;
            try {
                type = EntityList.getClassFromID(id);
                legacy = EntityList.getStringFromID(id);
            } catch (RuntimeException ignored) {
                continue;
            }
            if (type == null || legacy == null || !EntityLivingBase.class.isAssignableFrom(type)
                    || EntityPlayer.class.isAssignableFrom(type)) {
                continue;
            }
            String canonical = toCanonicalId(type.getSimpleName());
            if (!CLASS_TO_ID.containsKey(type)) {
                CLASS_TO_ID.put(type, canonical);
                ID_TO_CLASS.put(canonical, type);
            }
            ALIAS_TO_ID.put(legacy.toLowerCase(Locale.ROOT), canonical);
            ALIAS_TO_ID.put(canonical, canonical);
        }
    }

    /** Stable ids of every registered living entity, sorted. */
    public static List<String> listIds() {
        ensureBuilt();
        List<String> ids = new ArrayList<String>(ID_TO_CLASS.keySet());
        Collections.sort(ids);
        return ids;
    }

    /** Resolves a command/GUI entity argument to the canonical table id, or null. */
    public static String defaultLootTable(String entityId) {
        if (entityId == null) {
            return null;
        }
        String key = entityId.trim().toLowerCase(Locale.ROOT);
        if (key.startsWith("minecraft:")) {
            key = key.substring("minecraft:".length());
        }
        ensureBuilt();
        if (ID_TO_CLASS.containsKey(key)) {
            return key;
        }
        return ALIAS_TO_ID.get(key);
    }

    /** Canonical table id of a living entity instance, or null for unregistered/modded classes. */
    public static String idOf(EntityLivingBase entity) {
        if (entity == null) {
            return null;
        }
        ensureBuilt();
        for (Class<?> type = entity.getClass(); type != null && type != Object.class;
             type = type.getSuperclass()) {
            String id = CLASS_TO_ID.get(type);
            if (id != null) {
                return id;
            }
        }
        try {
            String legacy = EntityList.getEntityString(entity);
            if (legacy != null) {
                return ALIAS_TO_ID.get(legacy.toLowerCase(Locale.ROOT));
            }
        } catch (RuntimeException ignored) {
            // Fall through to null.
        }
        return null;
    }

    /** {@code EntityPigZombie -> zombie_pigman}; aligned with the modern vanilla ids. */
    static String toCanonicalId(String classSimpleName) {
        String name = classSimpleName;
        if (name.startsWith("Entity") && name.length() > 6) {
            name = name.substring(6);
        }
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            if (Character.isUpperCase(c)) {
                if (i > 0) {
                    char previous = name.charAt(i - 1);
                    boolean nextIsLower = i + 1 < name.length()
                            && Character.isLowerCase(name.charAt(i + 1));
                    if (Character.isLowerCase(previous) || Character.isDigit(previous)
                            || (Character.isUpperCase(previous) && nextIsLower)) {
                        out.append('_');
                    }
                }
                out.append(Character.toLowerCase(c));
            } else {
                out.append(c);
            }
        }
        String id = out.toString();
        if ("pig_zombie".equals(id)) {
            return "zombie_pigman";
        }
        if ("snowman".equals(id)) {
            return "snow_golem";
        }
        if ("wither_boss".equals(id)) {
            return "wither";
        }
        if ("giant_zombie".equals(id)) {
            return "giant";
        }
        if ("lava_slime".equals(id)) {
            return "magma_cube";
        }
        if ("zombie_villager".equals(id)) {
            return "zombie_villager";
        }
        return id;
    }
}
