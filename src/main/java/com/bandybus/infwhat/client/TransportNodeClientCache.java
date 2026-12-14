package com.bandybus.infwhat.client;

import com.bandybus.infwhat.network.TransportNodeSnapshotMessage;
import com.bandybus.infwhat.transport.BlockPosLite;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;

/** Last Transport Node snapshot, used by the world-space range renderer. */
@SideOnly(Side.CLIENT)
public final class TransportNodeClientCache {

    private static BlockPosLite nodePos;
    private static BlockPosLite linkPos;
    private static int radius;
    private static boolean visualEnabled;
    private static boolean visualAllowed;
    private static TransportNodeSnapshotMessage snapshot;

    private TransportNodeClientCache() {
    }

    public static void accept(TransportNodeSnapshotMessage packet) {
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

    public static BlockPosLite nodePos() {
        return nodePos;
    }

    public static BlockPosLite linkPos() {
        return linkPos;
    }

    public static int radius() {
        return radius;
    }

    public static boolean visible() {
        return snapshot != null && visualEnabled && visualAllowed;
    }

    public static TransportNodeSnapshotMessage snapshot() {
        return snapshot;
    }
}
