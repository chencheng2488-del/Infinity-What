package com.bandybus.infwhat.network;

import net.minecraft.class_2540;

/** Client -> server raw JSON save from the Loot Studio JSON editor. */
public final class LootStudioSaveJsonPacket {

    private final String entity;
    private final String json;

    public LootStudioSaveJsonPacket(String entity, String json) {
        this.entity = entity;
        this.json = json;
    }

    public String entity() {
        return entity;
    }

    public String json() {
        return json;
    }

    public static void encode(LootStudioSaveJsonPacket packet, class_2540 buffer) {
        buffer.method_10788(packet.entity, 128);
        buffer.method_10788(packet.json, 1_048_576);
    }

    public static LootStudioSaveJsonPacket decode(class_2540 buffer) {
        return new LootStudioSaveJsonPacket(buffer.method_10800(128), buffer.method_10800(1_048_576));
    }
}
