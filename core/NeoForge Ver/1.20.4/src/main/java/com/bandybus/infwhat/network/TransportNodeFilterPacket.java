package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterPacket implements CustomPacketPayload {

    public static final ResourceLocation ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_filter");

    private final BlockPos nodePos;
    private final List<String> filter;

    public TransportNodeFilterPacket(BlockPos nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = List.copyOf(filter);
    }

    public TransportNodeFilterPacket(FriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int count = buffer.readVarInt();
        if (count < 0 || count > 64 || count > buffer.readableBytes()) {
            throw new IllegalArgumentException("invalid filter count");
        }
        List<String> filter = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            filter.add(buffer.readUtf(128));
        }
        this.nodePos = pos;
        this.filter = List.copyOf(filter);
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.nodePos);
        buffer.writeVarInt(this.filter.size());
        for (String id : this.filter) {
            buffer.writeUtf(id);
        }
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    public static void handle(TransportNodeFilterPacket packet,
                              PlayPayloadContext context) {
        context.workHandler().submitAsync(() -> {
            ServerPlayer player = context.player().filter(ServerPlayer.class::isInstance)
                    .map(ServerPlayer.class::cast).orElse(null);
            if (player == null || !(player.level() instanceof ServerLevel level)) {
                return;
            }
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
    }
}
