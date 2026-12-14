package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;

import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Server -> client snapshot of a Transport Node. */
public final class TransportNodeSnapshotPacket implements CustomPacketPayload {

    public static final Type<TransportNodeSnapshotPacket> TYPE = new Type<>(
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_snapshot"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeSnapshotPacket> STREAM_CODEC =
            StreamCodec.of(TransportNodeSnapshotPacket::encode, TransportNodeSnapshotPacket::new);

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
        this.entries = List.copyOf(entries);
        this.filter = List.copyOf(filter);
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

    private static void encode(RegistryFriendlyByteBuf buffer, TransportNodeSnapshotPacket packet) {
        packet.encode(buffer);
    }

    private void encode(RegistryFriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.nodePos);
        buffer.writeBoolean(this.linked);
        buffer.writeBoolean(this.editable);
        buffer.writeVarInt(this.radius);
        buffer.writeVarInt(this.entries.size());
        for (Entry entry : this.entries) {
            buffer.writeBlockPos(entry.pos);
            buffer.writeByte(entry.state);
            buffer.writeBoolean(entry.visible);
            buffer.writeUtf(entry.name);
        }
        buffer.writeVarInt(this.filter.size());
        for (String id : this.filter) {
            buffer.writeUtf(id);
        }
        buffer.writeBoolean(this.fluidEnabled);
        buffer.writeBoolean(this.energyEnabled);
        buffer.writeVarInt(this.fluidCount);
        buffer.writeVarInt(this.energyCount);
        buffer.writeVarInt(this.itemRate);
        buffer.writeVarInt(this.fluidRate);
        buffer.writeVarInt(this.energyRate);
        buffer.writeBoolean(this.visualEnabled);
        buffer.writeBoolean(this.visualAllowed);
        buffer.writeBoolean(this.linkPos != null);
        if (this.linkPos != null) {
            buffer.writeBlockPos(this.linkPos);
        }
    }


    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    private TransportNodeSnapshotPacket(RegistryFriendlyByteBuf buffer) {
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
        this.nodePos = pos;
        this.linked = linked;
        this.editable = editable;
        this.radius = radius;
        this.entries = List.copyOf(entries);
        this.filter = List.copyOf(filter);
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

    public static void handle(TransportNodeSnapshotPacket packet,
                              IPayloadContext context) {
        context.enqueueWork(
                () -> TransportNodeClientHandler.handleSnapshot(packet));
    }

    public record Entry(BlockPos pos, byte state, boolean visible, String name) {
    }
}
