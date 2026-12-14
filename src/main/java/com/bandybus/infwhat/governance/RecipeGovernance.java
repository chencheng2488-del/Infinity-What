package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>Forge listened to {@code ServerStartedEvent}; the Fabric port subscribes to
 * {@code ServerLifecycleEvents.SERVER_STARTED} in {@code GovernanceEvents}.</p>
 */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void apply(MinecraftServer server) {
        if (server == null || !ServerGovernance.disableRecipes()) {
            return;
        }
        RecipeManager manager = server.getRecipeManager();
        List<String> ids = manager.getRecipes().stream()
                .map(recipe -> recipe.getId().toString())
                .collect(Collectors.toList());
        InfinityWhat.LOGGER.info("Infinity What: recipe ids before lock: {}", ids);
        List<Recipe<?>> filtered = manager.getRecipes().stream()
                .filter(recipe -> !recipe.getId().getNamespace().equals(InfinityWhat.MOD_ID))
                .collect(Collectors.toList());
        manager.replaceRecipes(filtered);
        InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                ids.size() - filtered.size());
    }
}
