package com.bandybus.infwhat.event;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.InfSuperBrewingStandBlockEntity;
import com.bandybus.infwhat.item.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.ExplosionEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Server-side B4 rituals triggered by the end of a falling anvil's lifecycle. */
public final class B4RitualEvents {
    private static final Map<UUID, Double> FALLING_ANVIL_STARTS = new ConcurrentHashMap<>();
    private static final TagKey<Fluid> HARMLESS_RITUAL_FLUIDS = TagKey.create(
            Registries.FLUID, ResourceLocation.fromNamespaceAndPath("infwhat", "harmless_ritual_fluids"));

    private B4RitualEvents() {
    }

    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (event.getEntity() instanceof FallingBlockEntity falling
                && falling.getBlockState().getBlock() instanceof AnvilBlock) {
            FALLING_ANVIL_STARTS.put(falling.getUUID(), falling.getY());
        }
    }

    public static void onServerStopping(ServerStoppingEvent event) {
        FALLING_ANVIL_STARTS.clear();
    }

    public static void onEntityLeave(EntityLeaveLevelEvent event) {
        if (!(event.getEntity() instanceof FallingBlockEntity falling)
                || !(falling.getBlockState().getBlock() instanceof AnvilBlock)
                || !(falling.level() instanceof ServerLevel level)) {
            return;
        }
        Double startY = FALLING_ANVIL_STARTS.remove(falling.getUUID());
        if (startY == null || startY - falling.getY() <= 10.0D) {
            return;
        }
        BlockPos landing = falling.blockPosition();
        if (!(level.getBlockState(landing).getBlock() instanceof AnvilBlock)) {
            return;
        }
        BlockPos target = landing.below();
        if (level.getBlockState(target).getBlock() != ModBlocks.INF_SUPER_BREWING_STAND.get()) {
            return;
        }
        InfSuperBrewingStandBlockEntity.upgradeBlock(level, target,
                ModBlocks.INF_SUPER_BREWING_STAND_II.get().defaultBlockState());
        level.setBlock(landing, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL);
    }

    /** Tier 2 -> 3 TNT route (provisional): harmless water adjacent, three catalyst items, one primed TNT within four blocks. */
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getExplosion().getDirectSourceEntity() instanceof PrimedTnt)) {
            return;
        }
        Vec3 center = event.getExplosion().center();
        int minX = (int) Math.floor(center.x - 4.0D);
        int minY = (int) Math.floor(center.y - 4.0D);
        int minZ = (int) Math.floor(center.z - 4.0D);
        int maxX = (int) Math.ceil(center.x + 4.0D);
        int maxY = (int) Math.ceil(center.y + 4.0D);
        int maxZ = (int) Math.ceil(center.z + 4.0D);
        for (BlockPos probe : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockPos pos = probe.immutable();
            if (level.getBlockState(pos).getBlock() != ModBlocks.INF_SUPER_BREWING_STAND_II.get()
                    || center.distanceToSqr(Vec3.atCenterOf(pos)) > 16.0D
                    || !hasAdjacentWater(level, pos)) {
                continue;
            }
            List<ItemEntity> ritualItems = level.getEntitiesOfClass(ItemEntity.class,
                    new AABB(pos).inflate(4.0D));
            int essence = 0, gunpowder = 0, breath = 0;
            List<ItemEntity> protectedItems = new ArrayList<>();
            for (ItemEntity itemEntity : ritualItems) {
                ItemStack stack = itemEntity.getItem();
                if (stack.is(ModItems.FORM_ESSENCE.get())) {
                    essence += stack.getCount();
                    protectedItems.add(itemEntity);
                } else if (stack.is(Items.GUNPOWDER)) {
                    gunpowder += stack.getCount();
                    protectedItems.add(itemEntity);
                } else if (stack.is(Items.DRAGON_BREATH)) {
                    breath += stack.getCount();
                    protectedItems.add(itemEntity);
                }
            }
            if (essence < 1 || gunpowder < 1 || breath < 1) {
                continue;
            }
            consumeOne(ritualItems, ModItems.FORM_ESSENCE.get(), protectedItems);
            consumeOne(ritualItems, Items.GUNPOWDER, protectedItems);
            consumeOne(ritualItems, Items.DRAGON_BREATH, protectedItems);
            InfSuperBrewingStandBlockEntity.upgradeBlock(level, pos,
                    ModBlocks.INF_SUPER_BREWING_STAND_III.get().defaultBlockState());
            event.getAffectedBlocks().removeIf(blockPos -> blockPos.equals(pos));
            event.getAffectedEntities().removeIf(entity -> protectedItems.contains(entity));
            return;
        }
    }

    private static boolean hasAdjacentWater(ServerLevel level, BlockPos pos) {
        if (isHarmlessFluid(level, pos)) {
            return true;
        }
        for (Direction direction : Direction.values()) {
            if (isHarmlessFluid(level, pos.relative(direction))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isHarmlessFluid(ServerLevel level, BlockPos pos) {
        var fluid = level.getFluidState(pos);
        return fluid.is(FluidTags.WATER) || fluid.is(HARMLESS_RITUAL_FLUIDS);
    }

    private static void consumeOne(List<ItemEntity> items, net.minecraft.world.item.Item item,
                                   List<ItemEntity> protectedItems) {
        for (ItemEntity itemEntity : items) {
            ItemStack stack = itemEntity.getItem();
            if (stack.is(item) && stack.getCount() > 0) {
                stack.shrink(1);
                if (stack.isEmpty()) {
                    itemEntity.discard();
                }
                protectedItems.add(itemEntity);
                return;
            }
        }
    }
}
