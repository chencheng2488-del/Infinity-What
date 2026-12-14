package com.bandybus.infwhat.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestPacket {

    private final BlockPos nodePos;

    public TransportNodeRequestPacket(BlockPos nodePos) {
        this.nodePos = nodePos;
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    public static void encode(TransportNodeRequestPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.nodePos);
    }

    public static TransportNodeRequestPacket decode(RegistryFriendlyByteBuf buffer) {
        return new TransportNodeRequestPacket(buffer.readBlockPos());
    }
}
