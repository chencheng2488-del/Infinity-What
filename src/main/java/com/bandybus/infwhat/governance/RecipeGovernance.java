package com.bandybus.infwhat.governance;

import com.bandybus.infwhat.InfinityWhat;
import net.minecraft.item.ItemStack;
import net.minecraft.item.crafting.CraftingManager;
import net.minecraft.item.crafting.IRecipe;
import net.minecraft.server.MinecraftServer;

import java.util.Iterator;
import java.util.List;

/**
 * Applies the optional recipe lock-down.
 *
 * <p>1.7.10 keeps every recipe in {@code CraftingManager.getInstance().getRecipeList()}; the
 * Infinity What recipes are recognised by the mod prefix of their output item's unlocalised
 * name, which also covers recipes added through {@code GameRegistry.addRecipe}.</p>
 */
public final class RecipeGovernance {

    private RecipeGovernance() {
    }

    public static void apply(MinecraftServer server) {
        if (!ServerGovernance.disableRecipes()) {
            return;
        }
        List<?> recipes = CraftingManager.getInstance().getRecipeList();
        Iterator<?> iterator = recipes.iterator();
        int removed = 0;
        while (iterator.hasNext()) {
            Object entry = iterator.next();
            if (!(entry instanceof IRecipe)) {
                continue;
            }
            ItemStack output = ((IRecipe) entry).getRecipeOutput();
            if (output == null || output.getItem() == null) {
                continue;
            }
            String name = output.getItem().getUnlocalizedName();
            if (name != null && name.startsWith(InfinityWhat.MODID + ".")) {
                iterator.remove();
                removed++;
            }
        }
        InfinityWhat.LOGGER.info("Infinity What: governance removed " + removed
                + " recipes (remaining " + recipes.size() + ")");
    }
}
