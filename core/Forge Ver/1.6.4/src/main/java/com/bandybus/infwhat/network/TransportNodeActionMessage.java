package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.BlockPosLite;

/** Client -> server Transport Node configuration action. */
public final class TransportNodeActionMessage {

    public static final int SET_RADIUS = 0;
    public static final int CYCLE_STATE = 1;
    public static final int TOGGLE_FLUID = 2;
    public static final int TOGGLE_ENERGY = 3;
    public static final int TOGGLE_VISUAL = 4;
    public static final int TOGGLE_BLOCK_VISUAL = 5;
    public static final int SET_ITEM_RATE = 6;
    public static final int SET_FLUID_RATE = 7;
    public static final int SET_ENERGY_RATE = 8;

    private final BlockPosLite nodePos;
    private final int action;
    private final BlockPosLite targetPos;
    private final int value;

    public TransportNodeActionMessage() {
        this(new BlockPosLite(0, 0, 0), 0, new BlockPosLite(0, 0, 0), 0);
    }

    public TransportNodeActionMessage(BlockPosLite nodePos, int action, BlockPosLite targetPos,
                                      int value) {
        this.nodePos = nodePos;
        this.action = action;
        this.targetPos = targetPos;
        this.value = value;
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }

    public int action() {
        return action;
    }

    public BlockPosLite targetPos() {
        return targetPos;
    }

    public int value() {
        return value;
    }
}
