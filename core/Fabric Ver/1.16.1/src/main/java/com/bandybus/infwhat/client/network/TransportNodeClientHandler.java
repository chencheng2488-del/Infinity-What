package com.bandybus.infwhat.client.network;

import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.minecraft.client.Minecraft;

/** Client-only bridge for Transport Node snapshots. */
public final class TransportNodeClientHandler {

    private TransportNodeClientHandler() {
    }

    public static void handleSnapshot(TransportNodeSnapshotPacket packet) {
        com.bandybus.infwhat.client.TransportNodeClientCache.accept(packet);
        if (Minecraft.getInstance().screen instanceof TransportNodeScreen) {
            ((TransportNodeScreen) Minecraft.getInstance().screen).acceptSnapshot(packet);
        }
    }
}
