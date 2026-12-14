package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>Forge listened to {@code ServerStartedEvent}; the Fabric port subscribes to
 * {@code ServerLifecycleEvents.SERVER_STARTED} in {@code GovernanceEvents}.</p>
 *
 * <p>1.20.2 moved loaded recipes behind {@link RecipeHolder}; the filter and replacement use the
 * holder id while keeping the 1.20.1 reference behavior.</p>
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
                .map(recipe -> recipe.id().toString())
                .collect(Collectors.toList());
        InfinityWhat.LOGGER.info("Infinity What: recipe ids before lock: {}", ids);
        List<RecipeHolder<?>> filtered = manager.getRecipes().stream()
                .filter(recipe -> !recipe.id().getNamespace().equals(InfinityWhat.MOD_ID))
                .collect(Collectors.toList());
        manager.replaceRecipes(filtered);
        InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                ids.size() - filtered.size());
    }
}