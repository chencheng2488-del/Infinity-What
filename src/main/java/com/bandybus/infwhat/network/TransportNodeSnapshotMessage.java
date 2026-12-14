package com.bandybus.infwhat.network;

import io.netty.buffer.ByteBuf;
import com.bandybus.infwhat.transport.BlockPosLite;
import cpw.mods.fml.common.network.simpleimpl.IMessage;
import cpw.mods.fml.common.network.simpleimpl.IMessageHandler;
import cpw.mods.fml.common.network.simpleimpl.MessageContext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/** Server -> client snapshot of a Transport Node. */
public final class TransportNodeSnapshotMessage implements IMessage {

    private BlockPosLite nodePos;
    private boolean linked;
    private boolean editable;
    private int radius;
    private List<Entry> entries;
    private List<String> filter;
    private boolean fluidEnabled;
    private boolean energyEnabled;
    private int fluidCount;
    private int energyCount;
    private int itemRate;
    private int fluidRate;
    private int energyRate;
    private boolean visualEnabled;
    private boolean visualAllowed;
    private BlockPosLite linkPos;

    public TransportNodeSnapshotMessage() {
        this.nodePos = new BlockPosLite(0, 0, 0);
        this.entries = new ArrayList<Entry>();
        this.filter = new ArrayList<String>();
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

    @Override
    public void fromBytes(ByteBuf buf) {
        this.nodePos = BlockPosLite.fromLong(buf.readLong());
        this.linked = buf.readBoolean();
        this.editable = buf.readBoolean();
        this.radius = buf.readInt();
        int count = buf.readInt();
        List<Entry> readEntries = new ArrayList<Entry>();
        if (count >= 0 && count <= 512 && count <= buf.readableBytes() / 10) {
            for (int i = 0; i < count; i++) {
                readEntries.add(new Entry(BlockPosLite.fromLong(buf.readLong()), buf.readByte(),
                        buf.readBoolean(), NetworkStringCodec.read(buf, 128)));
            }
        }
        this.entries = readEntries;
        int filterCount = buf.readInt();
        List<String> readFilter = new ArrayList<String>();
        if (filterCount >= 0 && filterCount <= 9) {
            for (int i = 0; i < filterCount; i++) {
                readFilter.add(NetworkStringCodec.read(buf, 128));
            }
        }
        this.filter = readFilter;
        this.fluidEnabled = buf.readBoolean();
        this.energyEnabled = buf.readBoolean();
        this.fluidCount = buf.readInt();
        this.energyCount = buf.readInt();
        this.itemRate = buf.readInt();
        this.fluidRate = buf.readInt();
        this.energyRate = buf.readInt();
        this.visualEnabled = buf.readBoolean();
        this.visualAllowed = buf.readBoolean();
        this.linkPos = buf.readBoolean() ? BlockPosLite.fromLong(buf.readLong()) : null;
    }

    @Override
    public void toBytes(ByteBuf buf) {
        buf.writeLong(this.nodePos.toLong());
        buf.writeBoolean(this.linked);
        buf.writeBoolean(this.editable);
        buf.writeInt(this.radius);
        buf.writeInt(this.entries.size());
        for (Entry entry : this.entries) {
            buf.writeLong(entry.pos.toLong());
            buf.writeByte(entry.state);
            buf.writeBoolean(entry.visible);
            NetworkStringCodec.write(buf, entry.name, 128);
        }
        buf.writeInt(this.filter.size());
        for (String id : this.filter) {
            NetworkStringCodec.write(buf, id, 128);
        }
        buf.writeBoolean(this.fluidEnabled);
        buf.writeBoolean(this.energyEnabled);
        buf.writeInt(this.fluidCount);
        buf.writeInt(this.energyCount);
        buf.writeInt(this.itemRate);
        buf.writeInt(this.fluidRate);
        buf.writeInt(this.energyRate);
        buf.writeBoolean(this.visualEnabled);
        buf.writeBoolean(this.visualAllowed);
        buf.writeBoolean(this.linkPos != null);
        if (this.linkPos != null) {
            buf.writeLong(this.linkPos.toLong());
        }
    }

    public static final class Handler
            implements IMessageHandler<TransportNodeSnapshotMessage, IMessage> {

        @Override
        public IMessage onMessage(final TransportNodeSnapshotMessage message, MessageContext ctx) {
            // Reflection keeps the dedicated server from ever resolving client-only classes.
            try {
                Class<?> type = Class.forName(
                        "com.bandybus.infwhat.client.network.TransportNodeClientHandler");
                type.getMethod("handleSnapshot", TransportNodeSnapshotMessage.class)
                        .invoke(null, message);
            } catch (ReflectiveOperationException ignored) {
                // Client handler absent on a dedicated server; nothing to do.
            }
            return null;
        }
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
