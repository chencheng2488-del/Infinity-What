package com.bandybus.infwhat.transport;

import net.fabricmc.fabric.api.transfer.v1.fluid.FluidStorage;
import net.fabricmc.fabric.api.transfer.v1.fluid.FluidVariant;
import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import org.jetbrains.annotations.Nullable;

/**
 * Fabric-side replacement for the item/fluid part of Forge's capability lookup.
 *
 * <p>Forge asked a block entity {@code getCapability(ITEM_HANDLER, side)}; Fabric asks the
 * {@link ItemStorage#SIDED} / {@link FluidStorage#SIDED} lookup for a {@code Storage} at a
 * world position. This class is the single place that knows how to translate "no side first,
 * then any side" into the Fabric Transfer API. No other transport class touches the lookups
 * directly, so a future API change is a one-file change here.</p>
 */
public final class ContainerAccess {

    private static final Direction[] SIDES = Direction.values();

    private ContainerAccess() {
    }

    /** Mirrors Forge's {@code findItemHandler}: the side-less storage first, then any side. */
    @Nullable
    public static Storage<ItemVariant> item(@Nullable BlockEntity be) {
        if (be == null) {
            return null;
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null) {
            return null;
        }
        Storage<ItemVariant> direct = ItemStorage.SIDED.find(level, pos, null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : SIDES) {
            Storage<ItemVariant> sided = ItemStorage.SIDED.find(level, pos, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    /** Mirrors Forge's {@code findFluidHandler}: the side-less storage first, then any side. */
    @Nullable
    public static Storage<FluidVariant> fluid(@Nullable BlockEntity be) {
        if (be == null) {
            return null;
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null) {
            return null;
        }
        Storage<FluidVariant> direct = FluidStorage.SIDED.find(level, pos, null);
        if (direct != null) {
            return direct;
        }
        for (Direction side : SIDES) {
            Storage<FluidVariant> sided = FluidStorage.SIDED.find(level, pos, side);
            if (sided != null) {
                return sided;
            }
        }
        return null;
    }

    public static boolean hasItem(@Nullable BlockEntity be) {
        return item(be) != null;
    }

    public static boolean hasFluid(@Nullable BlockEntity be) {
        return fluid(be) != null;
    }

    public static boolean hasEnergy(@Nullable BlockEntity be) {
        return EnergyAccess.hasEnergy(be);
    }
}
