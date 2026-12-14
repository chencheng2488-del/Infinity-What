package com.bandybus.infwhat.client.network;

import com.bandybus.infwhat.client.TransportNodeClientCache;
import com.bandybus.infwhat.client.gui.GuiTransportNode;
import com.bandybus.infwhat.network.TransportNodeSnapshotMessage;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import net.minecraft.client.Minecraft;

/** Client-only bridge for Transport Node snapshots (1.6.4 has no scheduled-task API). */
@SideOnly(Side.CLIENT)
public final class TransportNodeClientHandler {

    private TransportNodeClientHandler() {
    }

    /** Called reflectively from the network handler when a snapshot packet arrives. */
    public static void handleSnapshot(TransportNodeSnapshotMessage packet) {
        TransportNodeClientCache.accept(packet);
        Minecraft minecraft = Minecraft.getMinecraft();
        if (minecraft.currentScreen instanceof GuiTransportNode) {
            ((GuiTransportNode) minecraft.currentScreen).acceptSnapshot(packet);
        }
    }
}
