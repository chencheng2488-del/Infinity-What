package com.bandybus.infwhat.cooking;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

import java.util.Optional;
import java.util.List;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Deterministic B2 recipe priority for the four vanilla cooking recipe types only.
 * Priority: blasting, smoking, campfire cooking, smelting. Within one type:
 * shortest cooking time, then higher experience, then recipe id.
 */
public final class CookingRecipeResolver {
    public record Match(ResourceLocation id, ItemStack result, List<ItemStack> remainders, float experience,
                        int cookingTime, int priority) {
    }

    private record Cached(ItemStack key, Optional<Match> value) {
    }

    private static final Map<ItemStack, Cached> CACHE = new IdentityHashMap<>();

    private CookingRecipeResolver() {
    }

    /** Called after a data pack / recipe reload so cached matches are never stale. */
    public static void clearCache() {
        CACHE.clear();
    }

    public static Optional<Match> select(Level level, ItemStack input) {
        if (input.isEmpty() || level.getServer() == null) {
            return Optional.empty();
        }
        Cached cached = CACHE.get(input);
        if (cached != null && ItemStack.isSameItemSameTags(cached.key(), input)) {
            return cached.value();
        }
        Optional<Match> value = selectUncached(level, input);
        if (CACHE.size() >= 4096) {
            CACHE.clear();
        }
        CACHE.put(input, new Cached(input.copyWithCount(1), value));
        return value;
    }

    private static Optional<Match> selectUncached(Level level, ItemStack input) {
        Container recipeInput = new SingleRecipeContainer(input);
        Match best = null;
        for (Recipe<?> recipe : level.getServer().getRecipeManager().getRecipes()) {
            if (!(recipe instanceof AbstractCookingRecipe cooking)) {
                continue;
            }
            int priority = priority(cooking.getType());
            if (priority < 0 || !cooking.matches(recipeInput, level)) {
                continue;
            }
            ItemStack result = cooking.getResultItem(level.registryAccess()).copy();
            List<ItemStack> remainders = cooking.getRemainingItems(recipeInput).stream()
                    .filter(stack -> !stack.isEmpty())
                    .map(ItemStack::copy)
                    .toList();
            Match candidate = new Match(recipe.getId(), result, remainders, cooking.getExperience(),
                    cooking.getCookingTime(), priority);
            if (best == null || compare(candidate, best) < 0) {
                best = candidate;
            }
        }
        return Optional.ofNullable(best);
    }

    private static int priority(RecipeType<?> type) {
        if (type == RecipeType.BLASTING) {
            return 0;
        }
        if (type == RecipeType.SMOKING) {
            return 1;
        }
        if (type == RecipeType.CAMPFIRE_COOKING) {
            return 2;
        }
        if (type == RecipeType.SMELTING) {
            return 3;
        }
        return -1;
    }

    private static int compare(Match first, Match second) {
        int byPriority = Integer.compare(first.priority(), second.priority());
        if (byPriority != 0) {
            return byPriority;
        }
        int byTime = Integer.compare(first.cookingTime(), second.cookingTime());
        if (byTime != 0) {
            return byTime;
        }
        int byExperience = Float.compare(second.experience(), first.experience());
        if (byExperience != 0) {
            return byExperience;
        }
        return first.id().toString().compareTo(second.id().toString());
    }

    private static final class SingleRecipeContainer implements Container {
        private final ItemStack stack;

        private SingleRecipeContainer(ItemStack stack) {
            this.stack = stack;
        }

        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return stack.isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return slot == 0 ? stack : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
        }

        @Override
        public void setChanged() {
        }

        @Override
        public boolean stillValid(Player player) {
            return true;
        }

        @Override
        public void clearContent() {
        }
    }
}
