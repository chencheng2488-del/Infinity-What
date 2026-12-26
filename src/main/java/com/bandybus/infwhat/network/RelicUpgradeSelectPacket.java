package com.bandybus.infwhat.network;

import com.bandybus.infwhat.compat.relics.RelicUpgradeServer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client choice of one carried relic to upgrade with the totem. */
public final class RelicUpgradeSelectPacket {
    private final String key;
    private final int tier;
    private final long sequence;

    public RelicUpgradeSelectPacket(String key, int tier, long sequence) {
        this.key = key;
        this.tier = tier;
        this.sequence = sequence;
    }

    public static void encode(RelicUpgradeSelectPacket packet, FriendlyByteBuf buffer) {
        buffer.writeUtf(packet.key, 64);
        buffer.writeVarInt(packet.tier);
        buffer.writeLong(packet.sequence);
    }

    public static RelicUpgradeSelectPacket decode(FriendlyByteBuf buffer) {
        return new RelicUpgradeSelectPacket(buffer.readUtf(64), buffer.readVarInt(), buffer.readLong());
    }

    public static void handle(RelicUpgradeSelectPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null) {
                RelicUpgradeServer.select(player, packet.key, packet.tier, packet.sequence);
            }
        });
        context.setPacketHandled(true);
    }
}
