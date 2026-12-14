package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.BlockPosLite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterMessage {

    private final BlockPosLite nodePos;
    private final List<String> filter;

    public TransportNodeFilterMessage() {
        this.nodePos = new BlockPosLite(0, 0, 0);
        this.filter = new ArrayList<String>();
    }

    public TransportNodeFilterMessage(BlockPosLite nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = Collections.unmodifiableList(new ArrayList<String>(filter));
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }

    public List<String> filter() {
        return filter;
    }
}
