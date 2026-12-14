package com.bandybus.infwhat.transport;

import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;

/**
 * Energy adapter for the Transport Node FE channel.
 *
 * <p><b>1.16.5 blocker:</b> Fabric API has no energy API on any version, and the de-facto Fabric
 * FE API, Team Reborn Energy, requires Minecraft 1.17 or newer (2.1.0 requires {@code >=1.17};
 * 3.0.0 requires {@code >=1.19.4}). There is no Team Reborn Energy build for 1.16.5. The energy
 * channel is therefore disabled on this branch instead of pretending to move FE. Item and fluid
 * transfer stay fully functional through the Fabric Transfer API (present since 1.16.5 through
 * {@code fabric-transfer-api-v1} 1.5.0).</p>
 */
public final class EnergyAccess {

    /** Energy is not available on Minecraft 1.16.5 Fabric. */
    public static final boolean AVAILABLE = false;

    private EnergyAccess() {
    }

    public static boolean hasEnergy(@Nullable BlockEntity be) {
        return false;
    }
}
