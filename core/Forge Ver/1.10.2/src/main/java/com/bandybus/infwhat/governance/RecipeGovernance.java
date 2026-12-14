package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.config.InfinityWhatConfig;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.server.MinecraftServer;

import java.util.Iterator;
import java.util.List;

/**
 * Applies the optional recipe lock-down after the server has loaded its recipes.
 *
 * <p>Old Forge keeps recipes in a plain {@code List<IRecipe>} owned by
 * {@link CraftingManager}; this class removes the entries whose output is one of this
 * mod's items. Re-enabling recipes requires a restart, exactly like the modern release.</p>
 */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void apply(MinecraftServer server) {
        if (!InfinityWhatConfig.disableRecipes()) {
            return;
        }
        List<IRecipe> recipes = CraftingManager.getInstance().getRecipeList();
        int removed = 0;
        try {
            for (Iterator<IRecipe> iterator = recipes.iterator(); iterator.hasNext(); ) {
                IRecipe recipe = iterator.next();
                if (isInfinityWhatRecipe(recipe)) {
                    iterator.remove();
                    removed++;
                }
            }
        } catch (RuntimeException error) {
            InfinityWhat.LOGGER.warn("Infinity What: failed to filter recipes", error);
            return;
        }
        InfinityWhat.LOGGER.info(
                "Infinity What: governance removed {} recipes from CraftingManager", removed);
    }

    private static boolean isInfinityWhatRecipe(IRecipe recipe) {
        if (recipe == null) {
            return false;
        }
        ItemStack output = recipe.getRecipeOutput();
        return output != null && isInfinityWhatItem(output.getItem());
    }

    private static boolean isInfinityWhatItem(Item item) {
        if (item == null) {
            return false;
        }
        return item == ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR
                || item == ModItems.NODE_CONNECTOR
                || item == ModItems.LOOT_STUDIO
                || item == Item.getItemFromBlock(ModBlocks.INF_FLUID_GENERATOR)
                || item == Item.getItemFromBlock(ModBlocks.INF_ITEM_GENERATOR)
                || item == Item.getItemFromBlock(ModBlocks.STORAGE_CONTROLLER)
                || item == Item.getItemFromBlock(ModBlocks.TRANSPORT_NODE);
    }
}
