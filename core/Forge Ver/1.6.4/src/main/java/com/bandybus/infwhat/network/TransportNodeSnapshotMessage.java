package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.BlockPosLite;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Server -> client snapshot of a Transport Node. */
public final class TransportNodeSnapshotMessage {

    private final BlockPosLite nodePos;
    private final boolean linked;
    private final boolean editable;
    private final int radius;
    private final List<Entry> entries;
    private final List<String> filter;
    private final boolean fluidEnabled;
    private final boolean energyEnabled;
    private final int fluidCount;
    private final int energyCount;
    private final int itemRate;
    private final int fluidRate;
    private final int energyRate;
    private final boolean visualEnabled;
    private final boolean visualAllowed;
    private final BlockPosLite linkPos;

    public TransportNodeSnapshotMessage() {
        this(new BlockPosLite(0, 0, 0), false, false, 8, new ArrayList<Entry>(),
                new ArrayList<String>(), false, false, 0, 0, 8, 1000, 1000, true, false, null);
    }

    public TransportNodeSnapshotMessage(BlockPosLite nodePos, boolean linked, boolean editable,
                                        int radius, List<Entry> entries, List<String> filter,
                                        boolean fluidEnabled, boolean energyEnabled,
                                        int fluidCount, int energyCount,
                                        int itemRate, int fluidRate, int energyRate,
                                        boolean visualEnabled, boolean visualAllowed,
                                        BlockPosLite linkPos) {
        this.nodePos = nodePos;
        this.linked = linked;
        this.editable = editable;
        this.radius = radius;
        this.entries = Collections.unmodifiableList(new ArrayList<Entry>(entries));
        this.filter = Collections.unmodifiableList(new ArrayList<String>(filter));
        this.fluidEnabled = fluidEnabled;
        this.energyEnabled = energyEnabled;
        this.fluidCount = fluidCount;
        this.energyCount = energyCount;
        this.itemRate = itemRate;
        this.fluidRate = fluidRate;
        this.energyRate = energyRate;
        this.visualEnabled = visualEnabled;
        this.visualAllowed = visualAllowed;
        this.linkPos = linkPos;
    }

    public BlockPosLite nodePos() {
        return nodePos;
    }

    public boolean linked() {
        return linked;
    }

    public boolean editable() {
        return editable;
    }

    public int radius() {
        return radius;
    }

    public List<Entry> entries() {
        return entries;
    }

    public List<String> filter() {
        return filter;
    }

    public boolean fluidEnabled() {
        return fluidEnabled;
    }

    public boolean energyEnabled() {
        return energyEnabled;
    }

    public int fluidCount() {
        return fluidCount;
    }

    public int energyCount() {
        return energyCount;
    }

    public int itemRate() {
        return itemRate;
    }

    public int fluidRate() {
        return fluidRate;
    }

    public int energyRate() {
        return energyRate;
    }

    public boolean visualEnabled() {
        return visualEnabled;
    }

    public boolean visualAllowed() {
        return visualAllowed;
    }

    public BlockPosLite linkPos() {
        return linkPos;
    }

    public static final class Entry {
        private final BlockPosLite pos;
        private final byte state;
        private final boolean visible;
        private final String name;

        public Entry(BlockPosLite pos, byte state, boolean visible, String name) {
            this.pos = pos;
            this.state = state;
            this.visible = visible;
            this.name = name;
        }

        public BlockPosLite pos() {
            return pos;
        }

        public byte state() {
            return state;
        }

        public boolean visible() {
            return visible;
        }

        public String name() {
            return name;
        }

        @Override
        public boolean equals(Object other) {
            if (this == other) {
                return true;
            }
            if (!(other instanceof Entry)) {
                return false;
            }
            Entry entry = (Entry) other;
            return state == entry.state && visible == entry.visible
                    && Objects.equals(pos, entry.pos) && Objects.equals(name, entry.name);
        }

        @Override
        public int hashCode() {
            return Objects.hash(pos, state, visible, name);
        }
    }
}
