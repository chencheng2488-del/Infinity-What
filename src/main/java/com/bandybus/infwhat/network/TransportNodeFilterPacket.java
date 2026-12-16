package com.bandybus.infwhat.network;

import net.minecraft.server.permissions.Permissions;

import com.bandybus.infwhat.InfinityWhat;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.List;

/** Client -> server item filter update for a Transport Node. */
public final class TransportNodeFilterPacket implements CustomPacketPayload {

    public static final Type<TransportNodeFilterPacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "transport_node_filter"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeFilterPacket> STREAM_CODEC =
            StreamCodec.of((buffer, packet) -> {
                buffer.writeBlockPos(packet.nodePos);
                buffer.writeVarInt(packet.filter.size());
                for (String id : packet.filter) {
                    buffer.writeUtf(id, 128);
                }
            }, TransportNodeFilterPacket::new);

    private final BlockPos nodePos;
    private final List<String> filter;

    public TransportNodeFilterPacket(BlockPos nodePos, List<String> filter) {
        this.nodePos = nodePos;
        this.filter = List.copyOf(filter);
    }

    private TransportNodeFilterPacket(RegistryFriendlyByteBuf buffer) {
        BlockPos pos = buffer.readBlockPos();
        int count = buffer.readVarInt();
        if (count < 0 || count > 64) {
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
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TransportNodeFilterPacket packet,
                              IPayloadContext context) {
        context.enqueueWork(() -> {
            ServerPlayer player = context.player() instanceof ServerPlayer serverPlayer
                    ? serverPlayer : null;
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
                    && !player.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
                return;
            }
            List<String> clean = packet.filter.stream()
                    .filter(id -> id != null && !id.isBlank())
                    .filter(id -> Identifier.tryParse(id) != null)
                    .distinct()
                    .limit(9)
                    .toList();
            node.setItemFilter(clean);
            ModNetworking.sendTransportSnapshot(player, node);
        });
    }
}