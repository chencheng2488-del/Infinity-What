package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.event.server.ServerStartedEvent;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Applies the optional recipe lock-down after the server has loaded its recipes. */
public final class RecipeGovernance {
    private static MinecraftServer cachedServer;
    private static List<RecipeHolder<?>> removedRecipes = List.of();

    private RecipeGovernance() {
    }

    public static void onServerStarted(ServerStartedEvent event) {
        apply(event.getServer());
    }

    public static void apply(MinecraftServer server) {
        if (server == null) {
            return;
        }
        if (cachedServer != server) {
            cachedServer = server;
            removedRecipes = List.of();
        }
        RecipeManager manager = server.getRecipeManager();
        List<RecipeHolder<?>> recipes = new ArrayList<>(manager.getRecipes());
        if (ServerGovernance.disableRecipes()) {
            List<RecipeHolder<?>> filtered = recipes.stream()
                    .filter(recipe -> !recipe.id().getNamespace().equals(InfinityWhat.MOD_ID))
                    .toList();
            if (filtered.size() == recipes.size()) {
                return;
            }
            removedRecipes = recipes.stream()
                    .filter(recipe -> recipe.id().getNamespace().equals(InfinityWhat.MOD_ID))
                    .toList();
            manager.replaceRecipes(filtered);
            InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                    recipes.size() - filtered.size());
        } else if (!removedRecipes.isEmpty()) {
            Set<net.minecraft.resources.ResourceLocation> present = new HashSet<>();
            for (RecipeHolder<?> recipe : recipes) {
                present.add(recipe.id());
            }
            List<RecipeHolder<?>> restored = new ArrayList<>(recipes);
            for (RecipeHolder<?> recipe : removedRecipes) {
                if (present.add(recipe.id())) {
                    restored.add(recipe);
                }
            }
            int restoredCount = restored.size() - recipes.size();
            manager.replaceRecipes(restored);
            removedRecipes = List.of();
            InfinityWhat.LOGGER.info("Infinity What: governance restored {} recipes", restoredCount);
        }
    }
}
