package com.bandybus.infwhat.botany;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;
import java.util.List;
import java.util.Set;

/** Explicit namespace-gated adapter for mod seeds that place a regular CropBlock. */
public final class ModCropSeedAdapter implements SeedAdapter {
    private static final ResourceLocation ID = ResourceLocation.fromNamespaceAndPath("infwhat", "mod_crop_blocks");
    private static final Set<String> SUPPORTED_NAMESPACES = Set.of(
            "mysticalagriculture", "ars_nouveau", "industrialforegoing", "cobblemon");
    private static final Method GET_DROPS = resolveGetDrops();

    private static Method resolveGetDrops() {
        try {
            Method method = BlockBehaviour.class.getDeclaredMethod(
                    "getDrops", BlockState.class, LootParams.Builder.class);
            method.setAccessible(true);
            return method;
        } catch (ReflectiveOperationException error) {
            return null;
        }
    }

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
        LootParams.Builder builder = new LootParams.Builder(level)
                .withParameter(LootContextParams.BLOCK_STATE, mature)
                .withParameter(LootContextParams.ORIGIN, Vec3.atLowerCornerOf(BlockPos.ZERO))
                .withParameter(LootContextParams.TOOL, ItemStack.EMPTY);
        if (GET_DROPS == null) {
            return List.of();
        }
        try {
            Object result = GET_DROPS.invoke(block, mature, builder);
            if (result instanceof List<?> list) {
                return list.stream().filter(ItemStack.class::isInstance)
                        .map(ItemStack.class::cast).toList();
            }
        } catch (ReflectiveOperationException ignored) {
        }
        return List.of();
    }
}
