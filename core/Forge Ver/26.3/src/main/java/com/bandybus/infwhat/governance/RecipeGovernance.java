package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.listener.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.lang.reflect.Field;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>1.21.2+ replaced {@code RecipeManager#replaceRecipes} with an immutable {@code RecipeMap}
 * held in a private field. The field is located by type (so it survives runtime remapping) and
 * the derived property sets / displays are rebuilt with {@code finalizeRecipeLoading}.</p>
 */
@Mod.EventBusSubscriber(modid = InfinityWhat.MOD_ID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        apply(event.getServer());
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
            // 26.3 loads recipes from the RECIPE registry and builds the RecipeMap from a
            // HolderLookup; filter the lookup by the recipe values we want to keep.
            Set<Recipe<?>> keep = filtered.stream().map(RecipeHolder::value).collect(Collectors.toSet());
            HolderLookup.RegistryLookup<Recipe<?>> lookup = server.registryAccess()
                    .lookupOrThrow(Registries.RECIPE)
                    .filterElements(keep::contains);
            recipesField.set(manager, RecipeMap.create(lookup));
            for (Field field : RecipeManager.class.getDeclaredFields()) {
                if ("learnableRecipes".equals(field.getName())
                        && Collection.class.isAssignableFrom(field.getType())) {
                    field.setAccessible(true);
                    field.set(manager, List.copyOf(filtered));
                }
            }
            manager.finalizeRecipeLoading(server.getWorldData().enabledFeatures());
            InfinityWhat.LOGGER.info("Infinity What: governance removed {} recipes",
                    ids.size() - filtered.size());
        } catch (ReflectiveOperationException | RuntimeException exception) {
            InfinityWhat.LOGGER.warn(
                    "Infinity What: could not remove recipes on this Minecraft version", exception);
        }
    }
}
