package com.bandybus.infwhat.event;

import com.bandybus.infwhat.block.ModBlocks;
import com.bandybus.infwhat.block.entity.InfSuperBrewingStandBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Server-side B4 rituals triggered by the end of a falling anvil's lifecycle. */
public final class B4RitualEvents {
    private static final Map<UUID, Double> FALLING_ANVIL_STARTS = new HashMap<>();

    private B4RitualEvents() {
    }

    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getEntity() instanceof FallingBlockEntity falling
                && falling.getBlockState().getBlock() instanceof AnvilBlock) {
            FALLING_ANVIL_STARTS.put(falling.getUUID(), falling.getY());
        }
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
}
