package com.bandybus.infwhat.transport;

import net.minecraft.world.WorldServer;

/**
 * Energy channel placeholder for this Minecraft version.
 *
 * <p>Forge Energy ({@code net.minecraftforge.energy}) is not available on this version, so it
 * has no standard energy capability to move. The ENERGY channel keeps its state and GUI entry so a
 * save can be carried forward, but no energy is scanned or transferred. The 1.10.2 build adds the
 * Forge Energy implementation.</p>
 */
public final class TransportEnergyTransfer {

    private TransportEnergyTransfer() {
    }

    public static void tick(WorldServer level, TransportNodeTileEntity first) {
        // No Forge Energy API on 1.10.
    }
}
