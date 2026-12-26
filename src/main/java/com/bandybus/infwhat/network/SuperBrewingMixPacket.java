package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfSuperBrewingStandMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Tier-3 mix request. */
public final class SuperBrewingMixPacket {
    public static void encode(SuperBrewingMixPacket packet, FriendlyByteBuf buffer) {
    }

    public static SuperBrewingMixPacket decode(FriendlyByteBuf buffer) {
        return new SuperBrewingMixPacket();
    }

    public static void handle(SuperBrewingMixPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfSuperBrewingStandMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().mixPotions();
            }
        });
        context.setPacketHandled(true);
    }
}
