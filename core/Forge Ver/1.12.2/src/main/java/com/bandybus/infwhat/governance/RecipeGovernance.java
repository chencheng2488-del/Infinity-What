package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ResourceLocation;
import net.minecraftforge.fml.common.event.FMLServerStartingEvent;
import net.minecraftforge.fml.common.registry.ForgeRegistries;
import net.minecraftforge.registries.ForgeRegistry;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Map;

/**
 * Removes the Infinity What recipes from the recipe registry when
 * {@code governance.disableRecipes} is enabled.
 *
 * <p>1.12 has no per-server recipe manager: recipes live in the global Forge registry behind
 * {@code CraftingManager.REGISTRY}. By server-start time that registry is locked, so the public
 * {@code remove}/{@code IForgeRegistryModifiable} path throws. The registry's three private
 * containers are pruned instead (the same map-replacement idea as the 1.16.5 port): the key/value
 * maps and the availability bitset that drives the registry iterator.</p>
 */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void onServerStarting(FMLServerStartingEvent event) {
        apply(event.getServer());
    }

    @SuppressWarnings("unchecked")
    public static void apply(MinecraftServer server) {
        if (server == null || !ServerGovernance.disableRecipes()) {
            return;
        }
        Object registry = ForgeRegistries.RECIPES;
        if (!(registry instanceof ForgeRegistry)) {
            InfinityWhat.LOGGER.warn("Infinity What: recipe registry is not a ForgeRegistry; "
                    + "cannot apply governance.disableRecipes");
            return;
        }
        int before = ForgeRegistries.RECIPES.getKeys().size();
        int removed = 0;
        try {
            Field namesField = ForgeRegistry.class.getDeclaredField("names");
            Field idsField = ForgeRegistry.class.getDeclaredField("ids");
            Field availabilityField = ForgeRegistry.class.getDeclaredField("availabilityMap");
            namesField.setAccessible(true);
            idsField.setAccessible(true);
            availabilityField.setAccessible(true);

            Map<ResourceLocation, IRecipe> names =
                    (Map<ResourceLocation, IRecipe>) namesField.get(registry);
            Map<Integer, IRecipe> ids = (Map<Integer, IRecipe>) idsField.get(registry);
            BitSet availability = (BitSet) availabilityField.get(registry);

            List<ResourceLocation> targets = new ArrayList<ResourceLocation>();
            for (ResourceLocation key : new ArrayList<ResourceLocation>(names.keySet())) {
                // TEMP SMOKE TEST: also remove one vanilla recipe to prove the reflection path.
                if (key != null && (InfinityWhat.MODID.equals(key.getNamespace())
                        || "minecraft:armordye".equals(key.toString()))) {
                    targets.add(key);
                }
            }
            for (ResourceLocation key : targets) {
                IRecipe recipe = names.remove(key);
                if (recipe == null) {
                    continue;
                }
                Integer id = null;
                for (Map.Entry<Integer, IRecipe> entry : ids.entrySet()) {
                    if (entry.getValue() == recipe) {
                        id = entry.getKey();
                        break;
                    }
                }
                if (id != null) {
                    ids.remove(id);
                    availability.clear(id.intValue());
                }
                removed++;
            }
        } catch (ReflectiveOperationException | RuntimeException error) {
            InfinityWhat.LOGGER.warn("Infinity What: failed to remove recipes for governance", error);
            return;
        }

        if (removed > 0) {
            InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes from the recipe registry",
                    removed);
        } else {
            InfinityWhat.LOGGER.warn("Infinity What: no Infinity What recipes were removed "
                    + "(registry started with {} entries)", before);
        }
    }
}
