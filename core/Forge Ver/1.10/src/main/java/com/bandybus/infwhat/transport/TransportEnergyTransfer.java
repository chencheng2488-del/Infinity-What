package com.bandybus.infwhat.transport;

import net.minecraft.world.WorldServer;

/**
 * Energy channel placeholder for Minecraft 1.10.
 *
 * <p>Forge Energy ({@code net.minecraftforge.energy}) was introduced for 1.10.2, so this version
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
