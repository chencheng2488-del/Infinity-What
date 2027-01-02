package com.bandybus.infwhat.datagen;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.world.item.Items;
import net.minecraft.core.HolderLookup;
import net.minecraft.data.recipes.RecipeOutput;

import java.util.concurrent.CompletableFuture;

public class ModRecipeProvider extends RecipeProvider {

    public ModRecipeProvider(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput writer) {
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INF_FLUID_GENERATOR.get())
                .pattern("IDI")
                .pattern("DBD")
                .pattern("IDI")
                .define('I', Items.IRON_INGOT)
                .define('D', Items.DIAMOND)
                .define('B', Items.BUCKET)
                .unlockedBy("has_bucket", has(Items.BUCKET))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INF_ITEM_GENERATOR.get())
                .pattern("IDI")
                .pattern("DCD")
                .pattern("IDI")
                .define('I', Items.IRON_INGOT)
                .define('D', Items.DIAMOND)
                .define('C', Items.CHEST)
                .unlockedBy("has_chest", has(Items.CHEST))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR.get())
                .pattern(" P ")
                .pattern(" R ")
                .pattern(" I ")
                .define('P', Items.PAPER)
                .define('R', Items.REDSTONE)
                .define('I', Items.IRON_INGOT)
                .unlockedBy("has_paper", has(Items.PAPER))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.TRANSPORT_NODE.get())
                .pattern("IAI")
                .pattern("ACA")
                .pattern("IAI")
                .define('I', Items.IRON_INGOT)
                .define('A', Items.AMETHYST_SHARD)
                .define('C', Items.ENDER_PEARL)
                .unlockedBy("has_amethyst", has(Items.AMETHYST_SHARD))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.NODE_CONNECTOR.get())
                .pattern("  A")
                .pattern(" S ")
                .pattern("S  ")
                .define('A', Items.AMETHYST_SHARD)
                .define('S', Items.STICK)
                .unlockedBy("has_amethyst", has(Items.AMETHYST_SHARD))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.STORAGE_CONTROLLER.get())
                .pattern("ICI")
                .pattern("CMC")
                .pattern("ICI")
                .define('I', Items.IRON_INGOT)
                .define('C', Items.CHEST)
                .define('M', Items.COMPARATOR)
                .unlockedBy("has_comparator", has(Items.COMPARATOR))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INF_ENERGY_GENERATOR.get())
                .pattern("GRG")
                .pattern("RNR")
                .pattern("GRG")
                .define('G', Items.GOLD_BLOCK)
                .define('R', Items.REDSTONE_BLOCK)
                .define('N', Items.NETHER_STAR)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INF_FAST_FURNACE.get())
                .pattern("IRI")
                .pattern("RNR")
                .pattern("IRI")
                .define('I', Items.IRON_BLOCK)
                .define('R', Items.REDSTONE_BLOCK)
                .define('N', Items.NETHER_STAR)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INF_BOTANY_CHAMBER.get())
                .pattern("GEG")
                .pattern("EAE")
                .pattern("GEG")
                .define('G', Items.GLOWSTONE)
                .define('E', Items.EMERALD_BLOCK)
                .define('A', Items.AMETHYST_BLOCK)
                .unlockedBy("has_amethyst_block", has(Items.AMETHYST_BLOCK))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.BOTANY_SPEED_UPGRADE.get())
                .pattern("GSG")
                .pattern("SES")
                .pattern("GSG")
                .define('G', Items.GLOWSTONE_DUST)
                .define('S', Items.SUGAR)
                .define('E', Items.EMERALD)
                .unlockedBy("has_emerald", has(Items.EMERALD))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.INF_SUPER_BREWING_STAND.get())
                .pattern("GNG")
                .pattern("NBN")
                .pattern("GNG")
                .define('G', Items.GOLD_BLOCK)
                .define('N', Items.NETHER_STAR)
                .define('B', Items.BREWING_STAND)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(writer);

        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.FORM_ESSENCE.get(), 3)
                .requires(Items.FERMENTED_SPIDER_EYE)
                .requires(Items.GUNPOWDER)
                .requires(Items.DRAGON_BREATH)
                .unlockedBy("has_fermented_spider_eye", has(Items.FERMENTED_SPIDER_EYE))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.IMMORTAL_TOTEM.get())
                .pattern("GNG")
                .pattern("NTN")
                .pattern("GNG")
                .define('G', Items.GOLD_BLOCK)
                .define('N', Items.NETHER_STAR)
                .define('T', Items.TOTEM_OF_UNDYING)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.LOOT_STUDIO.get())
                .pattern("DRD")
                .pattern("ENE")
                .pattern("DRD")
                .define('D', Items.DIAMOND)
                .define('R', Items.REDSTONE)
                .define('E', Items.ENDER_PEARL)
                .define('N', Items.NETHER_STAR)
                .unlockedBy("has_nether_star", has(Items.NETHER_STAR))
                .save(writer);

        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.RELIC_UPGRADE_TOTEMS.get(0).get())
                .pattern("ADA")
                .pattern("DND")
                .pattern("ADA")
                .define('A', Items.AMETHYST_SHARD)
                .define('D', Items.DIAMOND)
                .define('N', Items.NETHER_STAR)
                .unlockedBy("has_amethyst_shard", has(Items.AMETHYST_SHARD))
                .save(writer);

        for (int tier = 2; tier <= ModItems.RELIC_UPGRADE_TOTEMS.size(); tier++) {
            ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModItems.RELIC_UPGRADE_TOTEMS.get(tier - 1).get())
                    .pattern("GNG")
                    .pattern("NTN")
                    .pattern("GNG")
                    .define('G', Items.GOLD_BLOCK)
                    .define('N', Items.NETHER_STAR)
                    .define('T', ModItems.RELIC_UPGRADE_TOTEMS.get(tier - 2).get())
                    .unlockedBy("has_totem_" + (tier - 1), has(ModItems.RELIC_UPGRADE_TOTEMS.get(tier - 2).get()))
                    .save(writer);
        }
    }
}
