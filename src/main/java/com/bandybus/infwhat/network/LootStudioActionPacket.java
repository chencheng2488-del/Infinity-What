package com.bandybus.infwhat.network;

import net.minecraft.network.RegistryFriendlyByteBuf;

/** Client -> server Loot Studio action ("read", "add", "set", "export", ...). */
public final class LootStudioActionPacket {

    private final String action;
    private final String entity;
    private final String item;
    private final String name;
    private final int index;
    private final int weight;
    private final int min;
    private final int max;

    public LootStudioActionPacket(String action, String entity, String item, String name,
                                  int index, int weight, int min, int max) {
        this.action = action;
        this.entity = entity;
        this.item = item;
        this.name = name;
        this.index = index;
        this.weight = weight;
        this.min = min;
        this.max = max;
    }

    public String action() {
        return action;
    }

    public String entity() {
        return entity;
    }

    public String item() {
        return item;
    }

    public String name() {
        return name;
    }

    public int index() {
        return index;
    }

    public int weight() {
        return weight;
    }

    public int min() {
        return min;
    }

    public int max() {
        return max;
    }

    public static void encode(LootStudioActionPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeUtf(packet.action, 32);
        buffer.writeUtf(packet.entity, 128);
        buffer.writeUtf(packet.item, 128);
        buffer.writeUtf(packet.name, 128);
        buffer.writeVarInt(packet.index);
        buffer.writeVarInt(packet.weight);
        buffer.writeVarInt(packet.min);
        buffer.writeVarInt(packet.max);
    }

    public static LootStudioActionPacket decode(RegistryFriendlyByteBuf buffer) {
        return new LootStudioActionPacket(buffer.readUtf(32), buffer.readUtf(128),
                buffer.readUtf(128), buffer.readUtf(128), buffer.readVarInt(),
                buffer.readVarInt(), buffer.readVarInt(), buffer.readVarInt());
    }
}
