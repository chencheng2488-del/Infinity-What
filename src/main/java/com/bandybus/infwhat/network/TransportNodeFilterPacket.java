package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.function.Supplier;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterPacket {

    private final BlockPos nodePos;
    private final List<String> filter;

    public TransportNodeFilterPacket(BlockPos nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = Collections.unmodifiableList(new ArrayList<>(filter));
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    public List<String> filter() {
        return filter;
    }

    public static void encode(TransportNodeFilterPacket packet, PacketBuffer buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeVarInt(packet.filter.size());
        for (String id : packet.filter) {
            buffer.writeUtf(id);
        }
    }

    public static TransportNodeFilterPacket decode(PacketBuffer buffer) {
        BlockPos pos = buffer.readBlockPos();
        int count = buffer.readVarInt();
        if (count < 0 || count > 64 || count > buffer.readableBytes()) {
            throw new IllegalArgumentException("invalid filter count");
        }
        List<String> filter = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            filter.add(buffer.readUtf(128));
        }
        return new TransportNodeFilterPacket(pos, filter);
    }

    public static void handle(TransportNodeFilterPacket packet,
                              Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayerEntity player = context.getSender();
            if (player == null || !(player.level instanceof ServerWorld)) {
                return;
            }
            ServerWorld level = (ServerWorld) player.level;
            if (!level.isLoaded(packet.nodePos)) {
                return;
            }
            TileEntity tileEntity = level.getBlockEntity(packet.nodePos);
            if (!(tileEntity instanceof TransportNodeBlockEntity)) {
                return;
            }
            TransportNodeBlockEntity node = (TransportNodeBlockEntity) tileEntity;
            if (player.distanceToSqr(packet.nodePos.getX() + 0.5, packet.nodePos.getY() + 0.5,
                    packet.nodePos.getZ() + 0.5) > 64.0) {
                return;
            }
            if (node.owner() != null && !node.owner().equals(player.getUUID())
                    && !player.hasPermissions(2)) {
                return;
            }
            List<String> clean = new ArrayList<>();
            for (String id : packet.filter) {
                if (clean.size() >= 9) {
                    break;
                }
                if (id == null || id.trim().isEmpty() || clean.contains(id)) {
                    continue;
                }
                if (ResourceLocation.tryParse(id) == null) {
                    continue;
                }
                clean.add(id);
            }
            node.setItemFilter(clean);
            ModNetworking.sendTransportSnapshot(player, node);
        });
        context.setPacketHandled(true);
    }
}
