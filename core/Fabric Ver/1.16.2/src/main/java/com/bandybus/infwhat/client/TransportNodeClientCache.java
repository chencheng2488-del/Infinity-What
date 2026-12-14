package com.bandybus.infwhat.client;

import com.bandybus.infwhat.network.TransportNodeSnapshotPacket;
import net.minecraft.class_2338;

/** Last Transport Node snapshot, used by the world-space range renderer. */
public final class TransportNodeClientCache {

    private static class_2338 nodePos;
    private static class_2338 linkPos;
    private static int radius;
    private static boolean visualEnabled;
    private static boolean visualAllowed;
    private static TransportNodeSnapshotPacket snapshot;

    private TransportNodeClientCache() {
    }

    public static void accept(TransportNodeSnapshotPacket packet) {
        snapshot = packet;
        nodePos = packet.nodePos();
        linkPos = packet.linkPos();
        radius = packet.radius();
        visualEnabled = packet.visualEnabled();
        visualAllowed = packet.visualAllowed();
    }

    public static void clear() {
        snapshot = null;
        nodePos = null;
        linkPos = null;
    }

    public static class_2338 nodePos() {
        return nodePos;
    }

    public static class_2338 linkPos() {
        return linkPos;
    }

    public static int radius() {
        return radius;
    }

    public static boolean visible() {
        return snapshot != null && visualEnabled && visualAllowed;
    }

    public static TransportNodeSnapshotPacket snapshot() {
        return snapshot;
    }
}
