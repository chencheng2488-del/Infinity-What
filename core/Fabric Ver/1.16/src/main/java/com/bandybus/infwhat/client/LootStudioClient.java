package com.bandybus.infwhat.client;

import com.bandybus.infwhat.client.screen.LootStudioDetailScreen;
import com.bandybus.infwhat.client.screen.LootStudioScreen;
import net.minecraft.class_310;

/** Client-only entry point; keeps the Screen class off the dedicated-server classpath. */
public final class LootStudioClient {

    private LootStudioClient() {
    }

    public static void open() {
        class_310.method_1551().method_1507(new LootStudioScreen());
    }

    public static void handleData(String table, String json) {
        if (class_310.method_1551().field_1755 instanceof LootStudioDetailScreen) {
            ((LootStudioDetailScreen) class_310.method_1551().field_1755).acceptData(table, json);
        }
    }
}
