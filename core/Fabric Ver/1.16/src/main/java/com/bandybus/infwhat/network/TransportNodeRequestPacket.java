package com.bandybus.infwhat.network;

import net.minecraft.class_2338;
import net.minecraft.class_2540;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestPacket {

    private final class_2338 nodePos;

    public TransportNodeRequestPacket(class_2338 nodePos) {
        this.nodePos = nodePos;
    }

    public class_2338 nodePos() {
        return nodePos;
    }

    public static void encode(TransportNodeRequestPacket packet, class_2540 buffer) {
        buffer.method_10807(packet.nodePos);
    }

    public static TransportNodeRequestPacket decode(class_2540 buffer) {
        return new TransportNodeRequestPacket(buffer.method_10811());
    }
}
