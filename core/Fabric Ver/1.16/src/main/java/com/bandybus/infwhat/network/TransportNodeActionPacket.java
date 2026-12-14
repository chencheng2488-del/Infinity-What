package com.bandybus.infwhat.network;

import net.minecraft.class_2338;
import net.minecraft.class_2540;

/** Client -> server Transport Node configuration action. */
public final class TransportNodeActionPacket {

    public static final int SET_RADIUS = 0;
    public static final int CYCLE_STATE = 1;
    public static final int TOGGLE_FLUID = 2;
    public static final int TOGGLE_ENERGY = 3;
    public static final int TOGGLE_VISUAL = 4;
    public static final int TOGGLE_BLOCK_VISUAL = 5;
    public static final int SET_ITEM_RATE = 6;
    public static final int SET_FLUID_RATE = 7;
    public static final int SET_ENERGY_RATE = 8;

    private final class_2338 nodePos;
    private final int action;
    private final class_2338 targetPos;
    private final int value;

    public TransportNodeActionPacket(class_2338 nodePos, int action, class_2338 targetPos, int value) {
        this.nodePos = nodePos;
        this.action = action;
        this.targetPos = targetPos;
        this.value = value;
    }

    public class_2338 nodePos() {
        return nodePos;
    }

    public int action() {
        return action;
    }

    public class_2338 targetPos() {
        return targetPos;
    }

    public int value() {
        return value;
    }

    public static void encode(TransportNodeActionPacket packet, class_2540 buffer) {
        buffer.method_10807(packet.nodePos);
        buffer.method_10804(packet.action);
        buffer.method_10807(packet.targetPos);
        buffer.method_10804(packet.value);
    }

    public static TransportNodeActionPacket decode(class_2540 buffer) {
        return new TransportNodeActionPacket(buffer.method_10811(), buffer.method_10816(),
                buffer.method_10811(), buffer.method_10816());
    }
}
