package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>Forge listened to {@code ServerStartedEvent}; the Fabric port subscribes to
 * {@code ServerLifecycleEvents.SERVER_STARTED} in {@code GovernanceEvents}.</p>
 *
 * <p>1.21.2+ replaced {@code RecipeManager#replaceRecipes} with an immutable {@code RecipeMap}
 * held in a private field. The field is located by type (so it survives runtime remapping) and
 * the derived property sets / displays are rebuilt with {@code finalizeRecipeLoading}. This is
 * the same approach used by the Forge/NeoForge ports for 1.21.2+.</p>
 */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void apply(MinecraftServer server) {
        if (server == null || !ServerGovernance.disableRecipes()) {
            return;
        }
        RecipeManager manager = server.getRecipeManager();
        Collection<RecipeHolder<?>> current = manager.getRecipes();
        List<String> ids = current.stream()
                .map(holder -> holder.id().identifier().toString())
                .collect(Collectors.toList());
        InfinityWhat.LOGGER.info("Infinity What: recipe ids before lock: {}", ids);
        List<RecipeHolder<?>> filtered = current.stream()
                .filter(holder -> !holder.id().identifier().getNamespace().equals(InfinityWhat.MOD_ID))
                .collect(Collectors.toList());
        try {
            Field recipesField = null;
            for (Field field : RecipeManager.class.getDeclaredFields()) {
                if (field.getType() == RecipeMap.class) {
                    recipesField = field;
                    break;
                }
            }
            if (recipesField == null) {
                throw new NoSuchFieldException("RecipeManager RecipeMap field not found");
            }
            recipesField.setAccessible(true);
            recipesField.set(manager, RecipeMap.create(filtered));
            manager.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
            InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                    ids.size() - filtered.size());
        } catch (ReflectiveOperationException | RuntimeException exception) {
            InfinityWhat.LOGGER.warn(
                    "Infinity What: could not remove recipes on this Minecraft version", exception);
        }
    }
}
