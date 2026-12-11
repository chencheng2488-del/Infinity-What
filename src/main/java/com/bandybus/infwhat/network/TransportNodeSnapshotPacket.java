package com.bandybus.infwhat.network;

import com.bandybus.infwhat.client.network.TransportNodeClientHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server -> client snapshot of a Transport Node. */
@SuppressWarnings("removal")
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
    private final boolean visualEnabled;
    private final boolean visualAllowed;

    public TransportNodeSnapshotPacket(BlockPos nodePos, boolean linked, boolean editable,
                                       int radius, List<Entry> entries, List<String> filter,
                                       boolean fluidEnabled, boolean energyEnabled,
                                       int fluidCount, int energyCount,
                                       boolean visualEnabled, boolean visualAllowed) {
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
        this.visualEnabled = visualEnabled;
        this.visualAllowed = visualAllowed;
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

    public boolean visualEnabled() {
        return visualEnabled;
    }

    public boolean visualAllowed() {
        return visualAllowed;
    }

    public static void encode(TransportNodeSnapshotPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeBoolean(packet.linked);
        buffer.writeBoolean(packet.editable);
        buffer.writeVarInt(packet.radius);
        buffer.writeVarInt(packet.entries.size());
        for (Entry entry : packet.entries) {
            buffer.writeBlockPos(entry.pos);
            buffer.writeByte(entry.state);
            buffer.writeBoolean(entry.visible);
        }
        buffer.writeVarInt(packet.filter.size());
        for (String id : packet.filter) {
            buffer.writeUtf(id);
        }
        buffer.writeBoolean(packet.fluidEnabled);
        buffer.writeBoolean(packet.energyEnabled);
        buffer.writeVarInt(packet.fluidCount);
        buffer.writeVarInt(packet.energyCount);
        buffer.writeBoolean(packet.visualEnabled);
        buffer.writeBoolean(packet.visualAllowed);
    }

    public static TransportNodeSnapshotPacket decode(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        boolean linked = buffer.readBoolean();
        boolean editable = buffer.readBoolean();
        int radius = buffer.readVarInt();
        int count = buffer.readVarInt();
        List<Entry> entries = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            entries.add(new Entry(buffer.readBlockPos(), buffer.readByte(), buffer.readBoolean()));
        }
        int filterCount = buffer.readVarInt();
        List<String> filter = new ArrayList<>(filterCount);
        for (int i = 0; i < filterCount; i++) {
            filter.add(buffer.readUtf());
        }
        return new TransportNodeSnapshotPacket(pos, linked, editable, radius, entries, filter,
                buffer.readBoolean(), buffer.readBoolean(), buffer.readVarInt(), buffer.readVarInt(),
                buffer.readBoolean(), buffer.readBoolean());
    }

    public static void handle(TransportNodeSnapshotPacket packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> TransportNodeClientHandler.handleSnapshot(packet)));
        context.setPacketHandled(true);
    }

    public record Entry(BlockPos pos, byte state, boolean visible) {
    }
}
