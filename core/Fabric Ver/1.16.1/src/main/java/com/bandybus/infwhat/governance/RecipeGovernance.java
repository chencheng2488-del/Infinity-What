package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.class_1860;
import net.minecraft.class_1863;
import net.minecraft.server.MinecraftServer;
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
        class_1863 manager = server.method_3772();
        List<String> ids = manager.method_8126().stream()
                .map(recipe -> recipe.method_8114().toString())
                .collect(Collectors.toList());
        InfinityWhat.LOGGER.info("Infinity What: recipe ids before lock: {}", ids);
        List<class_1860<?>> filtered = manager.method_8126().stream()
                .filter(recipe -> !recipe.method_8114().method_12836().equals(InfinityWhat.MOD_ID))
                .collect(Collectors.toList());
        manager.method_20702(filtered);
        InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                ids.size() - filtered.size());
    }
}
