package com.bandybus.infwhat.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.class_2338;
import net.minecraft.class_2540;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterPacket {

    private final class_2338 nodePos;
    private final List<String> filter;

    public TransportNodeFilterPacket(class_2338 nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = Collections.unmodifiableList(new ArrayList<>(filter));
    }

    public class_2338 nodePos() {
        return nodePos;
    }

    public List<String> filter() {
        return filter;
    }

    public static void encode(TransportNodeFilterPacket packet, class_2540 buffer) {
        buffer.method_10807(packet.nodePos);
        buffer.method_10804(packet.filter.size());
        for (String id : packet.filter) {
            buffer.method_10814(id);
        }
    }

    public static TransportNodeFilterPacket decode(class_2540 buffer) {
        class_2338 pos = buffer.method_10811();
        int count = buffer.method_10816();
        if (count < 0 || count > 64 || count > buffer.readableBytes()) {
            throw new IllegalArgumentException("invalid filter count");
        }
        List<String> filter = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            filter.add(buffer.method_10800(128));
        }
        return new TransportNodeFilterPacket(pos, filter);
    }
}
