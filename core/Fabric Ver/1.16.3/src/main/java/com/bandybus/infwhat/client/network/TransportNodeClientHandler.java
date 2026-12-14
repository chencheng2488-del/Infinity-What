package com.bandybus.infwhat.client.network;

import com.bandybus.infwhat.client.screen.TransportNodeScreen;
import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.minecraft.class_310;

/** Client-only bridge for Transport Node snapshots. */
public final class TransportNodeClientHandler {

    private TransportNodeClientHandler() {
    }

    public static void handleSnapshot(TransportNodeSnapshotPacket packet) {
        com.bandybus.infwhat.client.TransportNodeClientCache.accept(packet);
        if (class_310.method_1551().field_1755 instanceof TransportNodeScreen) {
            ((TransportNodeScreen) class_310.method_1551().field_1755).acceptSnapshot(packet);
        }
    }
}
