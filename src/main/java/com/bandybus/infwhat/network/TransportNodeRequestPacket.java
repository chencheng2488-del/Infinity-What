package com.bandybus.infwhat.network;

import com.bandybus.infwhat.transport.TransportNodeBlockEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.network.PacketBuffer;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.server.ServerWorld;
import net.minecraftforge.fml.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Client asks for the current Transport Node snapshot (screen open / refresh). */
public final class TransportNodeRequestPacket {

    private static final Map<UUID, Long> LAST_REQUEST = new HashMap<>();

    private final BlockPos nodePos;

    public TransportNodeRequestPacket(BlockPos nodePos) {
        this.nodePos = nodePos;
    }

    public BlockPos nodePos() {
        return nodePos;
    }

    public static void encode(TransportNodeRequestPacket packet, PacketBuffer buffer) {
        buffer.writeBlockPos(packet.nodePos);
    }

    public static TransportNodeRequestPacket decode(PacketBuffer buffer) {
        return new TransportNodeRequestPacket(buffer.readBlockPos());
    }

    public static void handle(TransportNodeRequestPacket packet,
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
