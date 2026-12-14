package com.bandybus.infwhat.network;

import net.minecraft.network.RegistryFriendlyByteBuf;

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

    public static void encode(LootStudioSaveJsonPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(packet.entity, 128);
        buffer.writeUtf(packet.json, 1_048_576);
    }

    public static LootStudioSaveJsonPacket decode(RegistryFriendlyByteBuf buffer) {
        return new LootStudioSaveJsonPacket(buffer.readUtf(128), buffer.readUtf(1_048_576));
    }
}
