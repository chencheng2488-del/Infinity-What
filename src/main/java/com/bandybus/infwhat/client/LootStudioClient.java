package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.LootStudioDetailScreen;
import com.bandybus.infwhat.client.screen.LootStudioScreen;
import net.minecraft.client.Minecraft;

/** Client-only entry point; keeps the Screen class off the dedicated-server classpath. */
public final class LootStudioClient {

    private LootStudioClient() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new LootStudioScreen());
    }

    public static void handleData(String table, String json) {
        if (Minecraft.getInstance().screen instanceof LootStudioDetailScreen) {
            ((LootStudioDetailScreen) Minecraft.getInstance().screen).acceptData(table, json);
        }
    }
}
