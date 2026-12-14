package com.bandybus.infwhat.network;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import net.minecraft.class_2338;
import net.minecraft.class_2540;

/** Server -> client snapshot of a Transport Node. */
public final class TransportNodeSnapshotPacket {

    private final class_2338 nodePos;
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
    private final class_2338 linkPos;

    public TransportNodeSnapshotPacket(class_2338 nodePos, boolean linked, boolean editable,
                                       int radius, List<Entry> entries, List<String> filter,
                                       boolean fluidEnabled, boolean energyEnabled,
                                       int fluidCount, int energyCount,
                                       int itemRate, int fluidRate, int energyRate,
                                       boolean visualEnabled, boolean visualAllowed,
                                       class_2338 linkPos) {
        this.nodePos = nodePos;
        this.linked = linked;
        this.editable = editable;
        this.radius = radius;
        this.entries = Collections.unmodifiableList(new ArrayList<>(entries));
        this.filter = Collections.unmodifiableList(new ArrayList<>(filter));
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

    public class_2338 nodePos() {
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

    public class_2338 linkPos() {
        return linkPos;
    }

    public static void encode(TransportNodeSnapshotPacket packet, class_2540 buffer) {
        buffer.method_10807(packet.nodePos);
        buffer.writeBoolean(packet.linked);
        buffer.writeBoolean(packet.editable);
        buffer.method_10804(packet.radius);
        buffer.method_10804(packet.entries.size());
        for (Entry entry : packet.entries) {
            buffer.method_10807(entry.pos);
            buffer.writeByte(entry.state);
            buffer.writeBoolean(entry.visible);
            buffer.method_10814(entry.name);
        }
        buffer.method_10804(packet.filter.size());
        for (String id : packet.filter) {
            buffer.method_10814(id);
        }
        buffer.writeBoolean(packet.fluidEnabled);
        buffer.writeBoolean(packet.energyEnabled);
        buffer.method_10804(packet.fluidCount);
        buffer.method_10804(packet.energyCount);
        buffer.method_10804(packet.itemRate);
        buffer.method_10804(packet.fluidRate);
        buffer.method_10804(packet.energyRate);
        buffer.writeBoolean(packet.visualEnabled);
        buffer.writeBoolean(packet.visualAllowed);
        buffer.writeBoolean(packet.linkPos != null);
        if (packet.linkPos != null) {
            buffer.method_10807(packet.linkPos);
        }
    }

    public static TransportNodeSnapshotPacket decode(class_2540 buffer) {
        class_2338 pos = buffer.method_10811();
        boolean linked = buffer.readBoolean();
        boolean editable = buffer.readBoolean();
        int radius = buffer.method_10816();
        int count = buffer.method_10816();
        if (count < 0 || count > 512 || count > buffer.readableBytes() / 10) {
            throw new IllegalArgumentException("invalid snapshot entry count");
        }
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new Entry(buffer.method_10811(), buffer.readByte(), buffer.readBoolean(),
                    buffer.method_10800(128)));
        }
        int filterCount = buffer.method_10816();
        if (filterCount < 0 || filterCount > 9) {
            throw new IllegalArgumentException("invalid filter count");
        }
        List<String> filter = new ArrayList<>(filterCount);
        for (int i = 0; i < filterCount; i++) {
            filter.add(buffer.method_10800(128));
        }
        boolean fluidEnabled = buffer.readBoolean();
        boolean energyEnabled = buffer.readBoolean();
        int fluidCount = buffer.method_10816();
        int energyCount = buffer.method_10816();
        int itemRate = buffer.method_10816();
        int fluidRate = buffer.method_10816();
        int energyRate = buffer.method_10816();
        boolean visualEnabled = buffer.readBoolean();
        boolean visualAllowed = buffer.readBoolean();
        class_2338 linkPos = buffer.readBoolean() ? buffer.method_10811() : null;
        return new TransportNodeSnapshotPacket(pos, linked, editable, radius, entries, filter,
                fluidEnabled, energyEnabled, fluidCount, energyCount,
                itemRate, fluidRate, energyRate, visualEnabled, visualAllowed, linkPos);
    }

    public static final class Entry {
        public final class_2338 pos;
        public final byte state;
        public final boolean visible;
        public final String name;

        public Entry(class_2338 pos, byte state, boolean visible, String name) {
            this.pos = pos;
            this.state = state;
            this.visible = visible;
            this.name = name;
        }

        public class_2338 pos() {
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
