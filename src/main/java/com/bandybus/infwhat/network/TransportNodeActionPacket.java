package com.bandybus.infwhat.network;

import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;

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

    private final BlockPos nodePos;
    private final int action;
    private final BlockPos targetPos;
    private final int value;

    public TransportNodeActionPacket(BlockPos nodePos, int action, BlockPos targetPos, int value) {
        this.nodePos = nodePos;
        this.action = action;
        this.targetPos = targetPos;
        this.value = value;
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    public int action() {
        return action;
    }

    public BlockPos targetPos() {
        return targetPos;
    }

    public int value() {
        return value;
    }

    public static void encode(TransportNodeActionPacket packet, RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeVarInt(packet.action);
        buffer.writeBlockPos(packet.targetPos);
        buffer.writeVarInt(packet.value);
    }

    public static TransportNodeActionPacket decode(RegistryFriendlyByteBuf buffer) {
        return new TransportNodeActionPacket(buffer.readBlockPos(), buffer.readVarInt(),
                buffer.readBlockPos(), buffer.readVarInt());
    }
}
