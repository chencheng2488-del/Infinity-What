package com.bandybus.infwhat;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.init.Blocks;
import net.minecraft.init.Items;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.fml.common.registry.GameRegistry;

/** Crafting recipes for the 1.9 release (registered in code). */
public final class ModRecipes {

    private ModRecipes() {
    }

    public static void register() {
        GameRegistry.addRecipe(new ItemStack(ModBlocks.INF_FLUID_GENERATOR),
                "IDI", "DBD", "IDI",
                'I', Items.iron_ingot, 'D', Items.diamond, 'B', Items.bucket);

        GameRegistry.addRecipe(new ItemStack(ModBlocks.INF_ITEM_GENERATOR),
                "IDI", "DCD", "IDI",
                'I', Items.iron_ingot, 'D', Items.diamond,
                'C', Item.getItemFromBlock(Blocks.chest));

        GameRegistry.addRecipe(new ItemStack(ModItems.INFINITE_SOURCE_CONFIG_REPLICATOR),
                " P ", " R ", " I ",
                'P', Items.paper, 'R', Items.redstone, 'I', Items.iron_ingot);

        GameRegistry.addRecipe(new ItemStack(ModBlocks.STORAGE_CONTROLLER),
                "ICI", "CMC", "ICI",
                'I', Items.iron_ingot, 'C', Item.getItemFromBlock(Blocks.chest),
                'M', Items.comparator);

        GameRegistry.addRecipe(new ItemStack(ModBlocks.TRANSPORT_NODE),
                "IQI", "QPQ", "IQI",
                'I', Items.iron_ingot, 'Q', Items.quartz, 'P', Items.ender_pearl);

        GameRegistry.addRecipe(new ItemStack(ModItems.NODE_CONNECTOR),
                "  Q", " S ", "S  ",
                'Q', Items.quartz, 'S', Items.stick);
    
        GameRegistry.addRecipe(new ItemStack(ModItems.LOOT_STUDIO),
                "DRD", "ENE", "DRD",
                'D', Items.diamond, 'R', Items.redstone, 'E', Items.ender_pearl, 'N', Items.nether_star);
}
}
