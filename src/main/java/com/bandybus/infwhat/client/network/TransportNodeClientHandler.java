package com.bandybus.infwhat.client.network;

import com.bandybus.infwhat.client.TransportNodeClientCache;
import com.bandybus.infwhat.client.gui.GuiTransportNode;
import com.bandybus.infwhat.network.TransportNodeSnapshotMessage;
import net.minecraft.client.Minecraft;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;

/** Client-only bridge for Transport Node snapshots. */
@SideOnly(Side.CLIENT)
public final class TransportNodeClientHandler {

    private TransportNodeClientHandler() {
    }

    /** Called reflectively from the snapshot message handler on the client network thread. */
    public static void handleSnapshot(final TransportNodeSnapshotMessage packet) {
        Minecraft.getMinecraft().addScheduledTask(new Runnable() {
            @Override
            public void run() {
                TransportNodeClientCache.accept(packet);
                if (Minecraft.getMinecraft().currentScreen instanceof GuiTransportNode) {
                    ((GuiTransportNode) Minecraft.getMinecraft().currentScreen)
                            .acceptSnapshot(packet);
                }
            }
        });
    }
}
