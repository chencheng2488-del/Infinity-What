package com.bandybus.infwhat.botany;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.Set;

/** Explicit namespace-gated adapter for mod seeds that place a regular CropBlock. */
public final class ModCropSeedAdapter implements SeedAdapter {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("infwhat", "mod_crop_blocks");
    private static final Set<String> SUPPORTED_NAMESPACES = Set.of(
            "mysticalagriculture", "ars_nouveau", "industrialforegoing", "cobblemon");

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean supports(ItemStack seed) {
        if (seed.isEmpty()) {
            return false;
        }
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(seed.getItem());
        return SUPPORTED_NAMESPACES.contains(id.getNamespace())
                && seed.getItem() instanceof BlockItem blockItem
                && blockItem.getBlock() instanceof CropBlock;
    }

    @Override
    public int baseGrowthTicks(ItemStack seed) {
        return 1200;
    }

    @Override
    public List<ItemStack> rollOutputs(ServerLevel level, ItemStack seed) {
        if (!(seed.getItem() instanceof BlockItem blockItem)
                || !(blockItem.getBlock() instanceof CropBlock crop)) {
            return List.of();
        }
        Block block = crop;
        BlockState mature = crop.getStateForAge(crop.getMaxAge());
        LootParams params = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, mature)
                .withParameter(LootContextParams.ORIGIN, Vec3.atLowerCornerOf(BlockPos.ZERO))
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY)
                .create(LootContextParamSets.BLOCK);
        return level.getServer().reloadableRegistries()
                .getLootTable(block.getLootTable())
                .getRandomItems(params);
    }
}
