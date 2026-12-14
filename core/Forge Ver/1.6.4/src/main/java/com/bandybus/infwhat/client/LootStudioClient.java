package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.LootStudioScreen;
import net.minecraft.client.Minecraft;

/**
 * Client-only bridge for Loot Studio.
 *
 * <p>Table data arrives on the network thread. It is parked here and picked up by the detail
 * screen on the client thread via {@link #takePending()}, so packets never touch a screen from
 * the netty thread.</p>
 */
public final class LootStudioClient {

    private static volatile String pendingTable;
    private static volatile String pendingJson;

    private LootStudioClient() {
    }

    /** Opens the Loot Studio entity list. */
    public static void open() {
        Minecraft.getMinecraft().displayGuiScreen(new LootStudioScreen());
    }

    /** Called reflectively by {@code LootStudioDataMessage} when table data arrives. */
    public static void handleData(String table, String json) {
        pendingTable = table;
        pendingJson = json;
    }

    /** Returns {@code {table, json}} once, or null when nothing is pending. */
    public static String[] takePending() {
        String table = pendingTable;
        if (table == null) {
            return null;
        }
        String json = pendingJson;
        pendingTable = null;
        pendingJson = null;
        return new String[]{table, json == null ? "{}" : json};
    }
}
