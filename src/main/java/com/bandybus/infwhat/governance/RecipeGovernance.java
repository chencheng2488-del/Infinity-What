package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

/** Applies the optional recipe lock-down after the server has loaded its recipes. */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void onServerStarted(ServerStartedEvent event) {
        apply(event.getServer());
    }

    public static void apply(MinecraftServer server) {
        if (server == null || !ServerGovernance.disableRecipes()) {
            return;
        }
        RecipeManager manager = server.getRecipeManager();
        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
        List<String> ids = recipes.stream()
                .map(recipe -> recipe.id().toString())
                .collect(Collectors.toList());
        InfinityWhat.LOGGER.info("Infinity What: recipe ids before lock: {}", ids);
        List<RecipeHolder<?>> filtered = recipes.stream()
                .filter(recipe -> !recipe.id().getNamespace().equals(InfinityWhat.MOD_ID))
                .collect(Collectors.toList());
        manager.replaceRecipes(filtered);
        InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                ids.size() - filtered.size());
    }
}
