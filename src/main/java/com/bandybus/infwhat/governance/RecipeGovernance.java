package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.fmlserverevents.FMLServerStartedEvent;

import java.util.List;
import java.util.stream.Collectors;

/** Applies the optional recipe lock-down after the server has loaded its recipes. */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void onServerStarted(FMLServerStartedEvent event) {
        apply(event.getServer());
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
