package com.bandybus.infwhat.loot;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;

import java.util.Locale;

/** Resolves the item ids used by Loot Studio tables on 1.7.10. */
public final class LootItemRegistry {

    private LootItemRegistry() {
    }

    /**
     * Resolves {@code minecraft:diamond}, {@code modid:item} or a numeric item id. Returns null
     * when the item does not exist.
     */
    public static Item resolve(String raw) {
        if (raw == null) {
            return null;
        }
        String id = raw.trim().toLowerCase(Locale.ROOT);
        if (id.isEmpty() || id.length() > 128) {
            return null;
        }
        String namespace;
        String path;
        int colon = id.indexOf(':');
        if (colon >= 0) {
            namespace = id.substring(0, colon);
            path = id.substring(colon + 1);
        } else {
            namespace = "minecraft";
            path = id;
        }
        if (namespace.isEmpty() || path.isEmpty()) {
            return null;
        }
        if (path.matches("\\d+")) {
            try {
                return Item.getItemById(Integer.parseInt(path));
            } catch (NumberFormatException ignored) {
                return null;
            }
        }
        return GameRegistry.findItem(namespace, path);
    }

    /** True when the item exists in this game instance. */
    public static boolean exists(String raw) {
        return resolve(raw) != null;
    }
}
