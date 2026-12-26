package com.bandybus.infwhat.botany;

import com.bandybus.infwhat.config.InfinityWhatConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CocoaBlock;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.NetherWartBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Initial vanilla crop adapter. It reads the real vanilla block loot table at
 * the mature age; other vanilla crops and modded adapters are not covered yet.
 */
public final class VanillaSeedAdapter implements SeedAdapter {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("infwhat", "vanilla_crops");
    private static final Map<Item, Block> CROPS = new LinkedHashMap<>();

    static {
        CROPS.put(Items.WHEAT_SEEDS, Blocks.WHEAT);
        CROPS.put(Items.CARROT, Blocks.CARROTS);
        CROPS.put(Items.POTATO, Blocks.POTATOES);
        CROPS.put(Items.BEETROOT_SEEDS, Blocks.BEETROOTS);
        CROPS.put(Items.NETHER_WART, Blocks.NETHER_WART);
        CROPS.put(Items.TORCHFLOWER_SEEDS, Blocks.TORCHFLOWER);
        CROPS.put(Items.SWEET_BERRIES, Blocks.SWEET_BERRY_BUSH);
        CROPS.put(Items.COCOA_BEANS, Blocks.COCOA);
        CROPS.put(Items.PUMPKIN_SEEDS, Blocks.PUMPKIN);
        CROPS.put(Items.MELON_SEEDS, Blocks.MELON);
        CROPS.put(Items.PITCHER_POD, Blocks.PITCHER_PLANT);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    @Override
    public boolean supports(ItemStack seed) {
        return !seed.isEmpty() && CROPS.containsKey(seed.getItem());
    }

    @Override
    public int baseGrowthTicks(ItemStack seed) {
        return InfinityWhatConfig.botanyBaseGrowthTicks();
    }

    @Override
    public List<ItemStack> rollOutputs(ServerLevel level, ItemStack seed) {
        Block block = CROPS.get(seed.getItem());
        BlockState mature;
        if (block == Blocks.NETHER_WART) {
            mature = block.defaultBlockState().setValue(NetherWartBlock.AGE, 3);
        } else if (block == Blocks.SWEET_BERRY_BUSH) {
            mature = block.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3);
        } else if (block == Blocks.COCOA) {
            mature = block.defaultBlockState().setValue(CocoaBlock.AGE, 2);
        } else if (block == Blocks.PUMPKIN || block == Blocks.MELON) {
            mature = block.defaultBlockState();
        } else if (block == Blocks.PITCHER_PLANT) {
            mature = block.defaultBlockState();
        } else if (block instanceof CropBlock crop) {
            mature = crop.getStateForAge(crop.getMaxAge());
        } else if (block == Blocks.TORCHFLOWER) {
            // The vanilla crop block always drops only seeds; the harvestable flower is
            // the separate torchflower block that replaces the crop at maturity.
            mature = block.defaultBlockState();
        } else {
            return List.of();
        }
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
