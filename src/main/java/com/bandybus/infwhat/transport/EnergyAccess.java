package com.bandybus.infwhat.transport;

import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import team.reborn.energy.api.EnergyStorage;

import org.jetbrains.annotations.Nullable;

/**
 * Fabric energy adapter for the Transport Node FE channel.
 *
 * <p><b>Missing Fabric API:</b> Fabric API 0.92.12+1.20.1 does not ship an energy API (there is
 * no {@code EnergyStorage} in Fabric API; energy was never merged into it). The de-facto Fabric
 * energy API is Team Reborn Energy, which is the Fabric equivalent of Forge Energy and is used
 * here as an isolated adapter. This class is the only file in the mod that mentions
 * {@code team.reborn.energy}; the rest of the node code talks to {@link EnergyAccess} so the
 * provider can be swapped or removed without touching transfer logic.</p>
 *
 * <p>The Team Reborn API is declared as a dependency in {@code build.gradle} and
 * {@code fabric.mod.json}. It exposes {@code EnergyStorage.SIDED}, a Fabric
 * {@code BlockApiLookup<EnergyStorage, Direction>}, with the same insert/extract shape as Forge's
 * {@code IEnergyStorage} (transactions replace the simulate boolean).</p>
 */
public final class EnergyAccess {

    private static final Direction[] SIDES = Direction.values();

    private EnergyAccess() {
    }

    /**
     * Forge's scan only checked capability presence. This is the Fabric equivalent of
     * {@code has(be, ForgeCapabilities.ENERGY)}: side-less lookup first, then every side.
     */
    public static boolean hasEnergy(@Nullable BlockEntity be) {
        if (be == null) {
            return false;
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null) {
            return false;
        }
        if (EnergyStorage.SIDED.find(level, pos, null) != null) {
            return true;
        }
        for (Direction side : SIDES) {
            if (EnergyStorage.SIDED.find(level, pos, side) != null) {
                return true;
            }
        }
        return false;
    }

    /**
     * Forge probed each side first and the side-less facade last, and only accepted a handler
     * that can actually move one unit. Some blocks expose a facade that claims to work but
     * returns 0; a transaction-simulated unit test filters those out, the same way Forge's
     * {@code extractEnergy(1, true)} / {@code receiveEnergy(1, true)} probe did.
     */
    @Nullable
    public static EnergyStorage findHandler(@Nullable BlockEntity be, boolean source) {
        if (be == null) {
            return null;
        }
        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        if (level == null) {
            return null;
        }
        for (Direction side : SIDES) {
            EnergyStorage sided = EnergyStorage.SIDED.find(level, pos, side);
            if (works(sided, source)) {
                return sided;
            }
        }
        EnergyStorage direct = EnergyStorage.SIDED.find(level, pos, null);
        if (works(direct, source)) {
            return direct;
        }
        return null;
    }

    private static boolean works(@Nullable EnergyStorage handler, boolean source) {
        if (handler == null) {
            return false;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long moved = source ? handler.extract(1L, transaction) : handler.insert(1L, transaction);
            return moved > 0L;
        }
    }
}
