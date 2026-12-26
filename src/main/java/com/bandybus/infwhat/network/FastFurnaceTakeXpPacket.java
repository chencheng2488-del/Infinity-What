package com.bandybus.infwhat.network;

import com.bandybus.infwhat.menu.InfFastFurnaceMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client asks the open fast furnace to give all stored experience points to the player. */
public final class FastFurnaceTakeXpPacket {
    public static void encode(FastFurnaceTakeXpPacket packet, FriendlyByteBuf buffer) {
    }

    public static FastFurnaceTakeXpPacket decode(FriendlyByteBuf buffer) {
        return new FastFurnaceTakeXpPacket();
    }

    public static void handle(FastFurnaceTakeXpPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> {
            ServerPlayer player = context.getSender();
            if (player != null && player.containerMenu instanceof InfFastFurnaceMenu menu
                    && menu.stillValid(player)) {
                menu.getBlockEntity().takeStoredExperience(player);
            }
        });
        context.setPacketHandled(true);
    }
}
