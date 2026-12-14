package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterPacket {

    private final BlockPos nodePos;
    private final List<String> filter;

    public TransportNodeFilterPacket(BlockPos nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = List.copyOf(filter);
    }

    public static void encode(TransportNodeFilterPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.nodePos);
        buffer.writeVarInt(packet.filter.size());
        for (String id : packet.filter) {
            buffer.writeUtf(id);
        }
    }

    public static TransportNodeFilterPacket decode(FriendlyByteBuf buffer) {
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
            ServerPlayer player = context.getSender();
            if (player == null || !(player.getLevel() instanceof ServerLevel)) {
                return;
            }
            ServerLevel level = (ServerLevel) player.getLevel();
            if (!level.isLoaded(packet.nodePos)
                    || !(level.getBlockEntity(packet.nodePos) instanceof TransportNodeBlockEntity node)) {
                return;
            }
            if (player.distanceToSqr(packet.nodePos.getX() + 0.5, packet.nodePos.getY() + 0.5,
                    packet.nodePos.getZ() + 0.5) > 64.0) {
                return;
            }
            if (node.owner() != null && !node.owner().equals(player.getUUID())
                    && !player.hasPermissions(2)) {
                return;
            }
            List<String> clean = packet.filter.stream()
                    .filter(id -> id != null && !id.isBlank())
                    .filter(id -> ResourceLocation.tryParse(id) != null)
                    .distinct()
                    .limit(9)
                    .toList();
            node.setItemFilter(clean);
            ModNetworking.sendTransportSnapshot(player, node);
        });
        context.setPacketHandled(true);
    }
}
