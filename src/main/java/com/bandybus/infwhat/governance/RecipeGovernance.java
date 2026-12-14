package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraftforge.event.server.ServerStartedEvent;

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
        List<String> ids = manager.getRecipes().stream()
                .map(holder -> holder.id().toString())
                .collect(Collectors.toList());
        InfinityWhat.LOGGER.info("Infinity What: recipe ids before lock: {}", ids);
        List<RecipeHolder<?>> filtered = manager.getRecipes().stream()
                .filter(holder -> !holder.id().getNamespace().equals(InfinityWhat.MOD_ID))
                .collect(Collectors.toList());
        manager.replaceRecipes(filtered);
        InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                ids.size() - filtered.size());
    }
}
