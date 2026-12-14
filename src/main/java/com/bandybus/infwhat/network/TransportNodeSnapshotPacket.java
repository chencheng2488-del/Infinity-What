package com.bandybus.infwhat.network;

import net.minecraft.network.PacketBuffer;
import net.minecraft.util.math.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

/** Server -> client snapshot of a Transport Node. */
public final class TransportNodeSnapshotPacket {

    private final BlockPos nodePos;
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
    private final BlockPos linkPos;

    public TransportNodeSnapshotPacket(BlockPos nodePos, boolean linked, boolean editable,
                                       int radius, List<Entry> entries, List<String> filter,
                                       boolean fluidEnabled, boolean energyEnabled,
                                       int fluidCount, int energyCount,
                                       int itemRate, int fluidRate, int energyRate,
                                       boolean visualEnabled, boolean visualAllowed,
                                       BlockPos linkPos) {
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

    public BlockPos nodePos() {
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

    public BlockPos linkPos() {
        return linkPos;
    }

    public static void encode(TransportNodeSnapshotPacket packet, PacketBuffer buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeBoolean(packet.linked);
        buffer.writeBoolean(packet.editable);
        buffer.writeVarInt(packet.radius);
        buffer.writeVarInt(packet.entries.size());
        for (Entry entry : packet.entries) {
            buffer.writeBlockPos(entry.pos);
            buffer.writeByte(entry.state);
            buffer.writeBoolean(entry.visible);
            buffer.writeUtf(entry.name);
        }
        buffer.writeVarInt(packet.filter.size());
        for (String id : packet.filter) {
            buffer.writeUtf(id);
        }
        buffer.writeBoolean(packet.fluidEnabled);
        buffer.writeBoolean(packet.energyEnabled);
        buffer.writeVarInt(packet.fluidCount);
        buffer.writeVarInt(packet.energyCount);
        buffer.writeVarInt(packet.itemRate);
        buffer.writeVarInt(packet.fluidRate);
        buffer.writeVarInt(packet.energyRate);
        buffer.writeBoolean(packet.visualEnabled);
        buffer.writeBoolean(packet.visualAllowed);
        buffer.writeBoolean(packet.linkPos != null);
        if (packet.linkPos != null) {
            buffer.writeBlockPos(packet.linkPos);
        }
    }

    public static TransportNodeSnapshotPacket decode(PacketBuffer buffer) {
        BlockPos pos = buffer.readBlockPos();
        boolean linked = buffer.readBoolean();
        boolean editable = buffer.readBoolean();
        int radius = buffer.readVarInt();
        int count = buffer.readVarInt();
        if (count < 0 || count > 512 || count > buffer.readableBytes() / 10) {
            throw new IllegalArgumentException("invalid snapshot entry count");
        }
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new Entry(buffer.readBlockPos(), buffer.readByte(), buffer.readBoolean(),
                    buffer.readUtf(128)));
        }
        int filterCount = buffer.readVarInt();
        if (filterCount < 0 || filterCount > 9) {
            throw new IllegalArgumentException("invalid filter count");
        }
        List<String> filter = new ArrayList<>(filterCount);
        for (int i = 0; i < filterCount; i++) {
            filter.add(buffer.readUtf(128));
        }
        boolean fluidEnabled = buffer.readBoolean();
        boolean energyEnabled = buffer.readBoolean();
        int fluidCount = buffer.readVarInt();
        int energyCount = buffer.readVarInt();
        int itemRate = buffer.readVarInt();
        int fluidRate = buffer.readVarInt();
        int energyRate = buffer.readVarInt();
        boolean visualEnabled = buffer.readBoolean();
        boolean visualAllowed = buffer.readBoolean();
        BlockPos linkPos = buffer.readBoolean() ? buffer.readBlockPos() : null;
        return new TransportNodeSnapshotPacket(pos, linked, editable, radius, entries, filter,
                fluidEnabled, energyEnabled, fluidCount, energyCount,
                itemRate, fluidRate, energyRate, visualEnabled, visualAllowed, linkPos);
    }

    public static void handle(TransportNodeSnapshotPacket packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> com.bandybus.infwhat.client.network.TransportNodeClientHandler
                        .handleSnapshot(packet)));
        context.setPacketHandled(true);
    }

    public static final class Entry {
        private final BlockPos pos;
        private final byte state;
        private final boolean visible;
        private final String name;

        public Entry(BlockPos pos, byte state, boolean visible, String name) {
            this.pos = pos;
            this.state = state;
            this.visible = visible;
            this.name = name;
        }

        public BlockPos pos() {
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
