package com.bandybus.infwhat.network;

import net.minecraft.server.permissions.Permissions;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.network.CustomPayloadEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestPacket {

    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private final BlockPos nodePos;

    public TransportNodeRequestPacket(BlockPos nodePos) {
        this.nodePos = nodePos;
    }

    public static void encode(TransportNodeRequestPacket packet, FriendlyByteBuf buffer) {
        buffer.writeBlockPos(packet.nodePos);
    }

    public static TransportNodeRequestPacket decode(FriendlyByteBuf buffer) {
        return new TransportNodeRequestPacket(buffer.readBlockPos());
    }

    public static void handle(TransportNodeRequestPacket packet, CustomPayloadEvent.Context context) {
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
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
        context.setPacketHandled(true);
    }
}
