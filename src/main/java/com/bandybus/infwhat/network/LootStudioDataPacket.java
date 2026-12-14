package com.bandybus.infwhat.network;

import net.minecraft.network.RegistryFriendlyByteBuf;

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

    public static void encode(LootStudioDataPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(packet.table, 256);
        buffer.writeUtf(packet.json, 2_000_000);
    }

    public static LootStudioDataPacket decode(RegistryFriendlyByteBuf buffer) {
        return new LootStudioDataPacket(buffer.readUtf(256), buffer.readUtf(2_000_000));
    }
}
