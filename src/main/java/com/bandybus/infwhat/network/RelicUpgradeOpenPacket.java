package com.bandybus.infwhat.network;

import com.bandybus.infwhat.client.RelicUpgradeClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/** Server to client candidate list for the Relic upgrade selector. */
public final class RelicUpgradeOpenPacket {
    private final int tier;
    private final List<Candidate> candidates;

    public RelicUpgradeOpenPacket(int tier, List<Candidate> candidates) {
        this.tier = tier;
        this.candidates = List.copyOf(candidates);
    }

    public int tier() {
        return tier;
    }

    public List<Candidate> candidates() {
        return candidates;
    }

    public record Candidate(String key, String itemId, boolean eligible) {
    }

    public static void encode(RelicUpgradeOpenPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.tier);
        buffer.writeVarInt(packet.candidates.size());
        for (Candidate candidate : packet.candidates) {
            buffer.writeUtf(candidate.key(), 64);
            buffer.writeUtf(candidate.itemId(), 256);
            buffer.writeBoolean(candidate.eligible());
        }
    }

    public static RelicUpgradeOpenPacket decode(FriendlyByteBuf buffer) {
        int tier = buffer.readVarInt();
        int size = Math.min(buffer.readVarInt(), 64);
        List<Candidate> candidates = new ArrayList<>(size);
        for (int i = 0; i < size; i++) {
            candidates.add(new Candidate(buffer.readUtf(64), buffer.readUtf(256),
                    buffer.readBoolean()));
        }
        return new RelicUpgradeOpenPacket(tier, candidates);
    }

    public static void handle(RelicUpgradeOpenPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> RelicUpgradeClient.open(packet.tier, packet.candidates)));
        context.setPacketHandled(true);
    }
}
