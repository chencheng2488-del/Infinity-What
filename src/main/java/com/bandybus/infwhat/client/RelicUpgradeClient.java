package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.RelicUpgradeScreen;
import com.bandybus.infwhat.network.RelicUpgradeOpenPacket;
import net.minecraft.client.Minecraft;

import java.util.List;

/** Client-only screen entry point, kept out of the common packet handlers. */
public final class RelicUpgradeClient {
    private RelicUpgradeClient() {
    }

    public static void open(int tier, List<RelicUpgradeOpenPacket.Candidate> candidates) {
        Minecraft.getInstance().setScreen(new RelicUpgradeScreen(tier, candidates));
    }
}
