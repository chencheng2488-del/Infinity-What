package com.bandybus.infwhat.datagen;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.data.DataGenerator;
import net.minecraft.data.IFinishedRecipe;
import net.minecraft.data.RecipeProvider;
import net.minecraft.data.ShapedRecipeBuilder;
import net.minecraft.item.Items;

import java.util.function.Consumer;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(DataGenerator generator) {
        super(generator);
    }

    @Override
    protected void buildShapelessRecipes(Consumer<IFinishedRecipe> writer) {
        ShapedRecipeBuilder.shaped(ModBlocks.INF_FLUID_GENERATOR.get())
                .pattern("IDI")
                .pattern("DBD")
                .pattern("IDI")
                .define('I', Items.IRON_INGOT)
                .define('D', Items.DIAMOND)
                .define('B', Items.BUCKET)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(writer);

        ShapedRecipeBuilder.shaped(ModBlocks.INF_ITEM_GENERATOR.get())
                .pattern("IDI")
                .pattern("DCD")
                .pattern("IDI")
                .define('I', Items.IRON_INGOT)
                .define('D', Items.DIAMOND)
                .define('C', Items.CHEST)
                .unlockedBy("has_chest", has(Items.CHEST))
                .save(writer);

        // 1.16.5 has no amethyst shard (added in 1.17); nether quartz fills the same
        // "crystalline" role in the transport recipes.
        ShapedRecipeBuilder.shaped(ModBlocks.TRANSPORT_NODE.get())
                .pattern("IQI")
                .pattern("QPQ")
                .pattern("IQI")
                .define('I', Items.IRON_INGOT)
                .define('Q', Items.QUARTZ)
                .define('P', Items.ENDER_PEARL)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(writer);

        ShapedRecipeBuilder.shaped(ModItems.NODE_CONNECTOR.get())
                .pattern("  Q")
                .pattern(" S ")
                .pattern("S  ")
                .define('Q', Items.QUARTZ)
                .define('S', Items.STICK)
                .unlockedBy("has_quartz", has(Items.QUARTZ))
                .save(writer);

        ShapedRecipeBuilder.shaped(ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR.get())
                .pattern(" P ")
                .pattern(" R ")
                .pattern(" I ")
                .define('P', Items.PAPER)
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(writer);

        ShapedRecipeBuilder.shaped(ModBlocks.STORAGE_CONTROLLER.get())
                .pattern("ICI")
                .pattern("CMC")
                .pattern("ICI")
                .define('I', Items.IRON_INGOT)
                .define('C', Items.CHEST)
                .define('M', Items.COMPARATOR)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(writer);
    }
}
