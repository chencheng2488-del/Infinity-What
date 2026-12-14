package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.BlockPosLite;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestMessage {

    private final BlockPosLite nodePos;

    public TransportNodeRequestMessage() {
        this.nodePos = new BlockPosLite(0, 0, 0);
    }

    public TransportNodeRequestMessage(BlockPosLite nodePos) {
        this.nodePos = nodePos;
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }
}
