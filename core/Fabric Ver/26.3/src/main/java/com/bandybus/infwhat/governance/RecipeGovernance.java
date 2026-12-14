package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import com.google.common.collect.ImmutableMap;
import com.google.common.collect.ImmutableMultimap;
import com.google.common.collect.Multimap;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>Forge listened to {@code ServerStartedEvent}; the Fabric port subscribes to
 * {@code ServerLifecycleEvents.SERVER_STARTED} in {@code GovernanceEvents}.</p>
 *
 * <p>26.3 builds {@code RecipeMap} from a recipe registry instead of a collection, so the
 * filtered map is rebuilt through {@code RecipeMap}'s private (byType, byKey) constructor.
 * The {@code RecipeManager} field is located by type so it survives runtime remapping; the
 * derived property sets / displays are rebuilt with {@code finalizeRecipeLoading}.</p>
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

            ImmutableMultimap.Builder<RecipeType<?>, RecipeHolder<?>> byType = ImmutableMultimap.builder();
            ImmutableMap.Builder<ResourceKey<Recipe<?>>, RecipeHolder<?>> byKey = ImmutableMap.builder();
            for (RecipeHolder<?> holder : filtered) {
                byType.put(holder.value().getType(), holder);
                byKey.put(holder.id(), holder);
            }
            Constructor<RecipeMap> constructor = RecipeMap.class.getDeclaredConstructor(Multimap.class, Map.class);
            constructor.setAccessible(true);
            RecipeMap filteredMap = constructor.newInstance(byType.build(), byKey.build());

            recipesField.set(manager, filteredMap);
            manager.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
            InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                    ids.size() - filtered.size());
        } catch (ReflectiveOperationException | RuntimeException exception) {
            InfinityWhat.LOGGER.warn(
                    "Infinity What: could not remove recipes on this Minecraft version", exception);
        }
    }
}
