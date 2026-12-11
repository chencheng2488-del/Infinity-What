package com.bandybus.infwhat.transport;

/**
 * Per-block direction between a Transport Node and one connected container.
 *
 * <p>This enum is stored per block position inside the node, not once per node.</p>
 */
public enum NodeState {
    NEUTRAL,
    INPUT,
    OUTPUT,
    MIXED;

    public NodeState reversed() {
        return switch (this) {
            case INPUT -> OUTPUT;
            case OUTPUT -> INPUT;
            case NEUTRAL, MIXED -> this;
        };
    }
}
