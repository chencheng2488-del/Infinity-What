package com.bandybus.infwhat.network;

import net.minecraft.server.permissions.Permissions;

import com.bandybus.infwhat.InfinityWhat;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestPacket implements CustomPacketPayload {

    public static final Type<TransportNodeRequestPacket> TYPE = new Type<>(
            Identifier.fromNamespaceAndPath(InfinityWhat.MOD_ID, "transport_node_request"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TransportNodeRequestPacket> STREAM_CODEC =
            StreamCodec.of((buffer, payload) -> buffer.writeBlockPos(payload.nodePos),
                    buffer -> new TransportNodeRequestPacket(buffer.readBlockPos()));

    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private final BlockPos nodePos;

    public TransportNodeRequestPacket(BlockPos nodePos) {
        this.nodePos = nodePos;
    }

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public static void handle(TransportNodeRequestPacket packet,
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
            long now = level.getGameTime();
            Long last = LAST_REQUEST.get(player.getUUID());
            if (last != null && now - last < 20L) {
                return;
            }
            LAST_REQUEST.put(player.getUUID(), now);
            node.pruneMissing(level);
            ModNetworking.sendTransportSnapshot(player, node);
        });
    }
}