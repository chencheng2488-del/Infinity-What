package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.item.crafting.RecipeManager;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.event.server.FMLServerStartedEvent;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>1.16.5 is built against official mappings, but the RecipeManager's map fields are
 * still SRG-named at runtime. Replace the immutable map fields with filtered copies
 * instead of calling a method whose runtime name cannot be resolved.</p>
 */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void onServerStarted(FMLServerStartedEvent event) {
        apply(event.getServer());
    }

    public static void apply(MinecraftServer server) {
        if (server == null || !InfinityWhatConfig.disableRecipes()) {
            return;
        }
        RecipeManager manager = server.getRecipeManager();
        int before = manager.getRecipes().size();
        int removed = 0;

        for (java.lang.reflect.Field field : RecipeManager.class.getDeclaredFields()) {
            if (!Map.class.isAssignableFrom(field.getType())) {
                continue;
            }
            try {
                field.setAccessible(true);
                Object raw = field.get(manager);
                if (!(raw instanceof Map)) {
                    continue;
                }
                int fieldRemoved = 0;
                Map<Object, Object> copy = new LinkedHashMap<Object, Object>();
                for (Map.Entry<?, ?> entry : ((Map<?, ?>) raw).entrySet()) {
                    Object key = entry.getKey();
                    if (key instanceof net.minecraft.util.ResourceLocation
                            && ((net.minecraft.util.ResourceLocation) key).getNamespace()
                            .equals(InfinityWhat.MOD_ID)) {
                        fieldRemoved++;
                        continue;
                    }
                    Object value = entry.getValue();
                    if (value instanceof Map) {
                        Map<Object, Object> nested = new LinkedHashMap<Object, Object>();
                        for (Map.Entry<?, ?> inner : ((Map<?, ?>) value).entrySet()) {
                            if (inner.getKey() instanceof net.minecraft.util.ResourceLocation
                                    && ((net.minecraft.util.ResourceLocation) inner.getKey()).getNamespace()
                                    .equals(InfinityWhat.MOD_ID)) {
                                fieldRemoved++;
                            } else {
                                nested.put(inner.getKey(), inner.getValue());
                            }
                        }
                        copy.put(key, nested);
                    } else {
                        copy.put(key, value);
                    }
                }
                if (fieldRemoved > 0) {
                    field.set(manager, copy);
                    removed += fieldRemoved;
                }
            } catch (ReflectiveOperationException | RuntimeException ignored) {
                // Try any other map field; one of them is the recipe table.
            }
        }

        if (removed > 0) {
            InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes from RecipeManager",
                    before - manager.getRecipes().size());
        } else {
            InfinityWhat.LOGGER.warn("Infinity What: no Infinity What recipes were removed");
        }
    }
}
