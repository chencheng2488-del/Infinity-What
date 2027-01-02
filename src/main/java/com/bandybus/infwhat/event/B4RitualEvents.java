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

    /** Tier 2 -> 3 TNT route: a dropped tier-2 stand in harmless fluid plus one of each catalyst, hit by primed TNT within four blocks. */
    public static void onExplosionDetonate(ExplosionEvent.Detonate event) {
        if (!(event.getLevel() instanceof ServerLevel level)
                || !(event.getExplosion().getDirectSourceEntity() instanceof PrimedTnt)) {
            return;
        }
        Vec3 center = event.getExplosion().center();
        AABB explosionBounds = new AABB(center.x - 4.0D, center.y - 4.0D, center.z - 4.0D,
                center.x + 4.0D, center.y + 4.0D, center.z + 4.0D);
        ItemEntity target = null;
        for (ItemEntity candidate : level.getEntitiesOfClass(ItemEntity.class, explosionBounds,
                entity -> !entity.isRemoved() && isHarmlessFluid(level, entity.blockPosition()))) {
            if (!candidate.getItem().is(ModBlocks.INF_SUPER_BREWING_STAND_II.get().asItem())
                    || center.distanceToSqr(candidate.position()) > 16.0D) {
                continue;
            }
            if (target == null || center.distanceToSqr(candidate.position())
                    < center.distanceToSqr(target.position())) {
                target = candidate;
            }
        }
        if (target == null) {
            return;
        }
        List<ItemEntity> ritualItems = level.getEntitiesOfClass(ItemEntity.class,
                new AABB(target.blockPosition()).inflate(4.0D),
                entity -> !entity.isRemoved() && isHarmlessFluid(level, entity.blockPosition()));
        int essence = 0, gunpowder = 0, breath = 0;
        List<ItemEntity> protectedItems = new ArrayList<>();
        protectedItems.add(target);
        for (ItemEntity itemEntity : ritualItems) {
            ItemStack stack = itemEntity.getItem();
            if (stack.is(ModItems.FORM_ESSENCE.get())) {
                essence += stack.getCount();
            } else if (stack.is(Items.GUNPOWDER)) {
                gunpowder += stack.getCount();
            } else if (stack.is(Items.DRAGON_BREATH)) {
                breath += stack.getCount();
            }
        }
        if (essence < 1 || gunpowder < 1 || breath < 1) {
            List<ItemEntity> consumedOnFailure = new ArrayList<>();
            if (essence > 0) {
                consumeOne(ritualItems, ModItems.FORM_ESSENCE.get(), consumedOnFailure);
            }
            if (gunpowder > 0) {
                consumeOne(ritualItems, Items.GUNPOWDER, consumedOnFailure);
            }
            if (breath > 0) {
                consumeOne(ritualItems, Items.DRAGON_BREATH, consumedOnFailure);
            }
            return;
        }
        consumeOne(ritualItems, ModItems.FORM_ESSENCE.get(), protectedItems);
        consumeOne(ritualItems, Items.GUNPOWDER, protectedItems);
        consumeOne(ritualItems, Items.DRAGON_BREATH, protectedItems);
        ItemStack upgraded = new ItemStack(ModBlocks.INF_SUPER_BREWING_STAND_III.get().asItem());
        if (target.getItem().has(net.minecraft.core.component.DataComponents.CUSTOM_NAME)) {
            upgraded.set(net.minecraft.core.component.DataComponents.CUSTOM_NAME,
                    target.getItem().get(net.minecraft.core.component.DataComponents.CUSTOM_NAME));
        }
        target.setItem(upgraded);
        event.getAffectedEntities().removeIf(protectedItems::contains);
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
