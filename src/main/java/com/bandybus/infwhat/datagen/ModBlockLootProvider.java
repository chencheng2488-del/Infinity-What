package com.bandybus.infwhat.datagen;

import com.bandybus.infwhat.block.ModBlocks;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.RegistryObject;

import java.util.Collections;

public class ModBlockLootProvider extends BlockLootSubProvider {

    protected ModBlockLootProvider() {
        super(Collections.emptySet(), FeatureFlags.REGISTRY.allFlags());
    }

    @Override
    protected void generate() {
        dropSelf(ModBlocks.INF_FLUID_GENERATOR.get());
        dropSelf(ModBlocks.INF_ITEM_GENERATOR.get());
        dropSelf(ModBlocks.INF_ENERGY_GENERATOR.get());
        dropSelf(ModBlocks.INF_FAST_FURNACE.get());
        dropSelf(ModBlocks.INF_SUPER_BREWING_STAND.get());
        dropSelf(ModBlocks.INF_BOTANY_CHAMBER.get());
        dropSelf(ModBlocks.INF_SUPER_BREWING_STAND_II.get());
        dropSelf(ModBlocks.INF_SUPER_BREWING_STAND_III.get());
        dropSelf(ModBlocks.TRANSPORT_NODE.get());
        dropSelf(ModBlocks.STORAGE_CONTROLLER.get());
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return ModBlocks.BLOCKS.getEntries().stream()
                .flatMap(RegistryObject::stream)::iterator;
    }
}
