package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Tier-2 transform request: target priority 0 normal, 1 splash, 2 lingering. */
public record SuperBrewingTransformPacket(int targetPriority) {
    public static void encode(SuperBrewingTransformPacket packet, FriendlyByteBuf buffer) {
        buffer.writeVarInt(packet.targetPriority);
    }

    public static SuperBrewingTransformPacket decode(FriendlyByteBuf buffer) {
        return new SuperBrewingTransformPacket(buffer.readVarInt());
    }

    public static void handle(SuperBrewingTransformPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfSuperBrewingStandMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().transformTo(packet.targetPriority);
            }
        });
        context.setPacketHandled(true);
    }
}
