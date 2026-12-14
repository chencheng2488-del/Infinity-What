package com.bandybus.infwhat.loot;

import cpw.mods.fml.common.registry.GameRegistry;
import net.minecraft.item.Item;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Resolves the item ids used by Loot Studio tables on 1.6.4.
 *
 * <p>1.6.4 has no namespaced item registry: vanilla items are numeric ids and only FML-registered
 * mod items have a {@code modid:name}. Resolution therefore accepts numeric ids, mod items via
 * {@code GameRegistry.findItem}, and vanilla names by unlocalised name ("diamond" matches
 * {@code item.diamond}) with aliases for names that differ from the modern ids (for example
 * {@code apple} -&gt; {@code item.appleRed}).</p>
 */
public final class LootItemRegistry {

    private static final Map<String, String> VANILLA_ALIASES = new HashMap<String, String>();

    static {
        VANILLA_ALIASES.put("apple", "applered");
        VANILLA_ALIASES.put("golden_apple", "applegold");
        VANILLA_ALIASES.put("string", "silk");
        VANILLA_ALIASES.put("spider_eye", "spidereye");
        VANILLA_ALIASES.put("ender_pearl", "enderpearl");
        VANILLA_ALIASES.put("blaze_rod", "blazerod");
        VANILLA_ALIASES.put("ghast_tear", "ghasttear");
        VANILLA_ALIASES.put("slime_ball", "slimeball");
        VANILLA_ALIASES.put("magma_cream", "magmacream");
        VANILLA_ALIASES.put("gold_nugget", "goldnugget");
        VANILLA_ALIASES.put("glowstone_dust", "glowstonedust");
        VANILLA_ALIASES.put("nether_star", "netherstar");
        VANILLA_ALIASES.put("ender_eye", "endereye");
        VANILLA_ALIASES.put("iron_ingot", "ingotiron");
        VANILLA_ALIASES.put("gold_ingot", "ingotgold");
        VANILLA_ALIASES.put("bucket", "bucketempty");
        VANILLA_ALIASES.put("glowstone", "glowstone");
        VANILLA_ALIASES.put("dye", "dyepowder");
        VANILLA_ALIASES.put("record_13", "record13");
        VANILLA_ALIASES.put("porkchop", "porkraw");
        VANILLA_ALIASES.put("cooked_porkchop", "porkcooked");
        VANILLA_ALIASES.put("beef", "beefraw");
        VANILLA_ALIASES.put("cooked_beef", "beefcooked");
        VANILLA_ALIASES.put("chicken", "chickenraw");
        VANILLA_ALIASES.put("cooked_chicken", "chickencooked");
        VANILLA_ALIASES.put("fish", "fishraw");
        VANILLA_ALIASES.put("cooked_fish", "fishcooked");
        VANILLA_ALIASES.put("rotten_flesh", "rottenflesh");
        VANILLA_ALIASES.put("potion", "potion");
        VANILLA_ALIASES.put("comparator", "comparator");
        VANILLA_ALIASES.put("nether_quartz", "netherquartz");
        VANILLA_ALIASES.put("clay_ball", "clayball");
        VANILLA_ALIASES.put("fermented_spider_eye", "fermentedspidereye");
        VANILLA_ALIASES.put("poisonous_potato", "potatopoisonous");
        VANILLA_ALIASES.put("speckled_melon", "speckledmelon");
        VANILLA_ALIASES.put("pumpkin_pie", "pumpkinpie");
        VANILLA_ALIASES.put("glass_bottle", "glassbottle");
        VANILLA_ALIASES.put("name_tag", "nametag");
    }

    private LootItemRegistry() {
    }

    /** Resolves a numeric id, {@code modid:name}, or vanilla name; null when unknown. */
    public static Item resolve(String raw) {
        if (raw == null) {
            return null;
        }
        String id = raw.trim().toLowerCase(Locale.ROOT);
        if (id.isEmpty() || id.length() > 128) {
            return null;
        }
        String namespace = null;
        String path = id;
        int colon = id.indexOf(':');
        if (colon >= 0) {
            namespace = id.substring(0, colon);
            path = id.substring(colon + 1);
            if (namespace.isEmpty() || path.isEmpty()) {
                return null;
            }
        }
        if (path.matches("\\d+")) {
            return byId(path);
        }
        if (namespace != null && !"minecraft".equals(namespace)) {
            Item modItem = GameRegistry.findItem(namespace, path);
            if (modItem != null) {
                return modItem;
            }
        }
        // Vanilla (or any FML-registered item): unlocalised-name scan.
        String target = path;
        String alias = VANILLA_ALIASES.get(target);
        if (alias != null) {
            target = alias;
        }
        for (int idIndex = 0; idIndex < Item.itemsList.length; idIndex++) {
            Item item = Item.itemsList[idIndex];
            if (item == null) {
                continue;
            }
            String unlocalized = item.getUnlocalizedName();
            if (unlocalized == null) {
                continue;
            }
            String name = unlocalized.toLowerCase(Locale.ROOT);
            if (name.startsWith("item.")) {
                name = name.substring(5);
            } else if (name.startsWith("tile.")) {
                name = name.substring(5);
            }
            if (name.equals(target) || name.equals(path)) {
                return item;
            }
        }
        // Last chance: an FML lookup for the namespace (also covers "minecraft" if registered).
        return GameRegistry.findItem(namespace == null ? "minecraft" : namespace, path);
    }

    private static Item byId(String digits) {
        try {
            int itemId = Integer.parseInt(digits);
            if (itemId >= 0 && itemId < Item.itemsList.length) {
                return Item.itemsList[itemId];
            }
        } catch (NumberFormatException ignored) {
            // Not a numeric id.
        }
        return null;
    }

    /** True when the item exists in this game instance. */
    public static boolean exists(String raw) {
        return resolve(raw) != null;
    }
}
