package com.bandybus.infwhat.client;

import net.minecraft.client.Minecraft;

public final class LootStudioClient {
    private LootStudioClient() {
    }

    public static void open() {
        Minecraft.getInstance().setScreen(new com.bandybus.infwhat.client.screen.LootStudioScreen());
    }

    public static void handleData(String table, String json) {
        if (Minecraft.getInstance().screen instanceof com.bandybus.infwhat.client.screen.LootStudioDetailScreen) {
            ((com.bandybus.infwhat.client.screen.LootStudioDetailScreen) Minecraft.getInstance().screen)
                    .acceptData(table, json);
        }
    }
}
