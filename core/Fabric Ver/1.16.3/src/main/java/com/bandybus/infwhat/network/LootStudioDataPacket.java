package com.bandybus.infwhat.network;

import net.minecraft.class_2540;

/** Server -> client loot table JSON for the open Loot Studio detail screen. */
public final class LootStudioDataPacket {

    private final String table;
    private final String json;

    public LootStudioDataPacket(String table, String json) {
        this.table = table;
        this.json = json;
    }

    public String table() {
        return table;
    }

    public String json() {
        return json;
    }

    public static void encode(LootStudioDataPacket packet, class_2540 buffer) {
        buffer.method_10788(packet.table, 256);
        buffer.method_10788(packet.json, 2_000_000);
    }

    public static LootStudioDataPacket decode(class_2540 buffer) {
        return new LootStudioDataPacket(buffer.method_10800(256), buffer.method_10800(2_000_000));
    }
}
