package com.bandybus.infwhat.network;

import net.minecraft.class_2540;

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

    public static void encode(LootStudioActionPacket packet, class_2540 buffer) {
        buffer.method_10788(packet.action, 32);
        buffer.method_10788(packet.entity, 128);
        buffer.method_10788(packet.item, 128);
        buffer.method_10788(packet.name, 128);
        buffer.method_10804(packet.index);
        buffer.method_10804(packet.weight);
        buffer.method_10804(packet.min);
        buffer.method_10804(packet.max);
    }

    public static LootStudioActionPacket decode(class_2540 buffer) {
        return new LootStudioActionPacket(buffer.method_10800(32), buffer.method_10800(128),
                buffer.method_10800(128), buffer.method_10800(128), buffer.method_10816(),
                buffer.method_10816(), buffer.method_10816(), buffer.method_10816());
    }
}
