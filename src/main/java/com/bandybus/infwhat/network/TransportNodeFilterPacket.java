package com.bandybus.infwhat.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterPacket {

    private final BlockPos nodePos;
    private final List<String> filter;

    public TransportNodeFilterPacket(BlockPos nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = Collections.unmodifiableList(new ArrayList<>(filter));
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    public List<String> filter() {
        return filter;
    }

    public static void encode(TransportNodeFilterPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeVarInt(packet.filter.size());
        for (String id : packet.filter) {
            buffer.writeUtf(id);
        }
    }

    public static TransportNodeFilterPacket decode(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int count = buffer.readVarInt();
        if (count < 0 || count > 64 || count > buffer.readableBytes()) {
            throw new IllegalArgumentException("invalid filter count");
        }
        List<String> filter = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            filter.add(buffer.readUtf(128));
        }
        return new TransportNodeFilterPacket(pos, filter);
    }
}
