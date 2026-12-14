package com.bandybus.infwhat.network;

import com.bandybus.infwhat.InfinityWhat;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.PlayPayloadContext;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestPacket implements CustomPacketPayload {

    public static final ResourceLocation ID =
            new ResourceLocation(InfinityWhat.MOD_ID, "transport_node_request");

    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private final BlockPos nodePos;

    public TransportNodeRequestPacket(BlockPos nodePos) {
        this.nodePos = nodePos;
    }

    public TransportNodeRequestPacket(FriendlyByteBuf buffer) {
        this(buffer.readBlockPos());
    }

    @Override
    public void write(FriendlyByteBuf buffer) {
        buffer.writeBlockPos(this.nodePos);
    }

    @Override
    public ResourceLocation id() {
        return ID;
    }

    public static void handle(TransportNodeRequestPacket packet,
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
